package ru.pogrebnyak.colloquium;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import static net.minecraft.server.command.CommandManager.literal;
import static net.minecraft.server.command.CommandManager.argument;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.server.MinecraftServer;
import net.minecraft.command.argument.EntityArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class PogrebnyakMod implements ModInitializer {
    // Register the custom mob type once so the server can spawn it and clients can render it.
    public static final EntityType<PogrebnyakEntity> POGREBNYAK = Registry.register(
            Registries.ENTITY_TYPE,
            Identifier.of("pogrebnyak", "pogrebnyak"),
            FabricEntityTypeBuilder.create(SpawnGroup.MISC, PogrebnyakEntity::new)
                    .dimensions(EntityDimensions.fixed(0.6f, 1.8f))
                    .trackRangeBlocks(10)
                    .trackedUpdateRate(2)
                    .build()
    );
    private static final long TIME_LIMIT_TICKS = 60L * 20L; // Minecraft runs at 20 ticks per second.
    private static final int ARRIVAL_BLINDNESS_TICKS = 3 * 20;
    private static final int DEFAULT_MIN_INTERVAL_MINUTES = 20;
    private static final int DEFAULT_MAX_INTERVAL_MINUTES = 30;
    private static final int MAX_INTERVAL_MINUTES = 10080;
    private static final int DEFAULT_ESCAPE_CHANCE_DENOMINATOR = 100;
    private static final int MAX_ESCAPE_CHANCE_DENOMINATOR = 1_000_000;
    private static final int SPAWN_RADIUS = 5;
    private static final Random RANDOM = new Random();
    // At most one encounter is usually active; an encounter stores its question, timer, and entity.
    private final Map<UUID, Encounter> active = new HashMap<>();
    // Only deaths of these ordinary teacher entities should start the boss exam.
    private final Set<UUID> pogrebnyakEntities = new HashSet<>();
    // Player UUIDs are stable across name changes, so exclusions survive renames.
    private final Set<UUID> disabledPlayers = new HashSet<>();
    private List<Question> questions = List.of();
    private long nextEncounterAt;
    private int minIntervalMinutes = DEFAULT_MIN_INTERVAL_MINUTES;
    private int maxIntervalMinutes = DEFAULT_MAX_INTERVAL_MINUTES;
    private int escapeChanceDenominator = DEFAULT_ESCAPE_CHANCE_DENOMINATOR;

    @Override public void onInitialize() {
        FabricDefaultAttributeRegistry.register(POGREBNYAK, MobEntity.createMobAttributes().build());
        questions = loadQuestions();
        loadConfig();
        // Start the automatic timer after the world is ready.
        ServerLifecycleEvents.SERVER_STARTED.register(server -> nextEncounterAt = server.getOverworld().getTime() + nextDelayTicks());
        // Register player/admin commands. Admin subcommands require operator level 2.
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(
                literal("pogrebnyak")
                        .executes(context -> {
                            ServerPlayerEntity player = context.getSource().getPlayer();
                            if (player == null) {
                                context.getSource().sendError(Text.literal("Команду нужно выполнить от имени игрока."));
                                return 0;
                            }
                            if (disabledPlayers.contains(player.getUuid())) {
                                context.getSource().sendError(Text.literal("Погребняк отключён для тебя."));
                                return 0;
                            }
                            if (active.containsKey(player.getUuid())) {
                                context.getSource().sendError(Text.literal("Погребняк уже задаёт тебе вопрос!"));
                                return 0;
                            }
                            startEncounter(context.getSource().getServer(), player, context.getSource().getServer().getOverworld().getTime(), 0);
                            return 1;
                        })
                        .then(literal("question").requires(source -> source.hasPermissionLevel(2))
                                .then(argument("player", EntityArgumentType.player())
                                        .then(argument("number", IntegerArgumentType.integer(1, 10000))
                                                .executes(context -> {
                                                    ServerPlayerEntity target = EntityArgumentType.getPlayer(context, "player");
                                                    int number = IntegerArgumentType.getInteger(context, "number");
                                                    if (number > questions.size()) {
                                                        context.getSource().sendError(Text.literal("Номер вопроса должен быть от 1 до " + questions.size() + "."));
                                                        return 0;
                                                    }
                                                    if (disabledPlayers.contains(target.getUuid())) {
                                                        context.getSource().sendError(Text.literal("Погребняк отключён для этого игрока."));
                                                        return 0;
                                                    }
                                                    if (active.containsKey(target.getUuid())) {
                                                        context.getSource().sendError(Text.literal("У этого игрока уже идёт коллоквиум."));
                                                        return 0;
                                                    }
                                                    MinecraftServer server = context.getSource().getServer();
                                                    startEncounter(server, target, server.getOverworld().getTime(), number);
                                                    context.getSource().sendFeedback(() -> Text.literal("Погребняк задал игроку " + target.getName().getString() + " вопрос №" + number + "."), false);
                                                    return 1;
                                                }))))
                        .then(literal("interval").requires(source -> source.hasPermissionLevel(2))
                                .then(argument("min", IntegerArgumentType.integer(1, MAX_INTERVAL_MINUTES))
                                        .then(argument("max", IntegerArgumentType.integer(1, MAX_INTERVAL_MINUTES))
                                                .executes(context -> {
                                                    int min = IntegerArgumentType.getInteger(context, "min");
                                                    int max = IntegerArgumentType.getInteger(context, "max");
                                                    if (min > max) {
                                                        context.getSource().sendError(Text.literal("Минимум не может быть больше максимума."));
                                                        return 0;
                                                    }
                                                    minIntervalMinutes = min;
                                                    maxIntervalMinutes = max;
                                                    saveConfig();
                                                    MinecraftServer server = context.getSource().getServer();
                                                    nextEncounterAt = server.getOverworld().getTime() + nextDelayTicks();
                                                    context.getSource().sendFeedback(() -> Text.literal("Интервал появления: " + min + "–" + max + " игровых минут. Настройка сохранена."), false);
                                                    return 1;
                                                }))))
                        .then(literal("disable").requires(source -> source.hasPermissionLevel(2))
                                .then(argument("player", EntityArgumentType.player()).executes(context -> {
                                    ServerPlayerEntity target = EntityArgumentType.getPlayer(context, "player");
                                    disabledPlayers.add(target.getUuid());
                                    saveConfig();
                                    context.getSource().sendFeedback(() -> Text.literal("Погребняк больше не будет появляться у " + target.getName().getString() + "."), false);
                                    return 1;
                                })))
                        .then(literal("enable").requires(source -> source.hasPermissionLevel(2))
                                .then(argument("player", EntityArgumentType.player()).executes(context -> {
                                    ServerPlayerEntity target = EntityArgumentType.getPlayer(context, "player");
                                    disabledPlayers.remove(target.getUuid());
                                    saveConfig();
                                    context.getSource().sendFeedback(() -> Text.literal("Погребняк снова может появляться у " + target.getName().getString() + "."), false);
                                    return 1;
                                })))
                        .then(literal("escapechance").requires(source -> source.hasPermissionLevel(2))
                                .then(argument("denominator", IntegerArgumentType.integer(1, MAX_ESCAPE_CHANCE_DENOMINATOR))
                                        .executes(context -> {
                                            escapeChanceDenominator = IntegerArgumentType.getInteger(context, "denominator");
                                            saveConfig();
                                            context.getSource().sendFeedback(() -> Text.literal("Шанс ухода по фразе: 1 к " + escapeChanceDenominator + ". Настройка сохранена."), false);
                                            return 1;
                                        })))));
        // Chat answers, disconnect cleanup, and the kill-to-boss transition all run server-side.
        ServerTickEvents.END_SERVER_TICK.register(this::tick);
        ServerMessageEvents.CHAT_MESSAGE.register((message, player, params) -> handleAnswer(player, message.getContent().getString()));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            Encounter encounter = active.remove(handler.player.getUuid());
            if (encounter != null) {
                discardTeacher(encounter.teacher);
                clearBossBar(encounter, handler.player);
            }
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (!pogrebnyakEntities.remove(entity.getUuid())) return;
            if (damageSource.getAttacker() instanceof ServerPlayerEntity killer) {
                startReexamination(killer);
            }
        });
    }

    private void tick(MinecraftServer server) {
        // Advance active timers, keep the questioned player in place, and start scheduled encounters.
        long now = server.getOverworld().getTime();
        Iterator<Map.Entry<UUID, Encounter>> it = active.entrySet().iterator();
        while (it.hasNext()) {
            var entry = it.next();
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(entry.getKey());
            Encounter e = entry.getValue();
            if (player == null) { it.remove(); continue; }
            long left = e.deadline - now;
            if (player.squaredDistanceTo(e.x, e.y, e.z) > 0.0004) {
                player.requestTeleport(e.x, e.y, e.z);
            }
            player.setVelocity(Vec3d.ZERO);
            player.velocityModified = true;
            if (left <= 0) {
                if (e.reexamination) {
                    it.remove();
                    playBossDeparture(player.getWorld(), e.x, e.y, e.z);
                    discardTeacher(e.teacher);
                    clearBossBar(e, player);
                    player.removeStatusEffect(StatusEffects.BLINDNESS);
                    player.kill();
                    player.sendMessage(Text.literal("§4Погребняк: пересдача провалена. Незачёт!"), false);
                } else {
                    player.networkHandler.disconnect(Text.literal("Погребняк не дождался ответа. Пересдача — в следующий раз."));
                    it.remove();
                    discardTeacher(e.teacher);
                }
            } else if (left == 20L * 10L || left == 20L * 5L) {
                player.sendMessage(Text.literal("§cПогребняк: осталось " + (left / 20) + " сек.!"), false);
            }
        }
        if (active.isEmpty() && now >= nextEncounterAt && !questions.isEmpty()) {
            List<ServerPlayerEntity> eligible = server.getPlayerManager().getPlayerList().stream()
                    .filter(player -> !disabledPlayers.contains(player.getUuid())).toList();
            if (!eligible.isEmpty()) {
                ServerPlayerEntity target = eligible.get(RANDOM.nextInt(eligible.size()));
                startEncounter(server, target, now, 0);
            } else {
                nextEncounterAt = now + nextDelayTicks();
            }
        }
    }

    private void startEncounter(MinecraftServer server, ServerPlayerEntity player, long now, int questionNumber) {
        // questionNumber == 0 means random; a positive number is the operator's 1-based selection.
        Question q = questionNumber > 0 ? questions.get(questionNumber - 1) : questions.get(RANDOM.nextInt(questions.size()));
        World world = player.getWorld();
        // Put the teacher in front of the player and explicitly turn the model back toward them.
        double yawRadians = Math.toRadians(player.getYaw());
        double spawnX = player.getX() - Math.sin(yawRadians) * 1.8;
        double spawnZ = player.getZ() + Math.cos(yawRadians) * 1.8;
        BlockPos pos = BlockPos.ofFloored(spawnX, player.getY(), spawnZ);
        PogrebnyakEntity teacher = POGREBNYAK.create(world);
        if (teacher != null) {
            float facePlayerYaw = yawToward(spawnX, spawnZ, player.getX(), player.getZ());
            teacher.refreshPositionAndAngles(spawnX, player.getY(), spawnZ, facePlayerYaw, 0f);
            teacher.setYaw(facePlayerYaw);
            teacher.setBodyYaw(facePlayerYaw);
            teacher.setHeadYaw(facePlayerYaw);
            teacher.setCustomName(Text.literal("§6Погребняк"));
            teacher.setCustomNameVisible(true);
            teacher.setAiDisabled(true);
            world.spawnEntity(teacher);
            pogrebnyakEntities.add(teacher.getUuid());
        }
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, ARRIVAL_BLINDNESS_TICKS, 0, false, false, true));
        active.put(player.getUuid(), new Encounter(q, now + TIME_LIMIT_TICKS, teacher, player.getX(), player.getY(), player.getZ(), false, List.of(), 0, null));
        player.sendMessage(Text.literal("§6§lПогребняк появился! §fВопрос: §e" + q.text), false);
        playBossArrival(player.getWorld(), player.getX(), player.getY(), player.getZ());
        player.sendMessage(Text.literal("§7Ответь сообщением в чат. На ответ 1 минута."), false);
        nextEncounterAt = now + nextDelayTicks();
    }

    private void startReexamination(ServerPlayerEntity player) {
        // Killing the exam boss must not recursively create another boss; only tracked normal teachers do this.
        if (disabledPlayers.contains(player.getUuid())) return;
        player.sendMessage(Text.literal("§4Вы разгневали Погребняка! §cОн ждёт вас на пересдаче."), false);
        Encounter previous = active.remove(player.getUuid());
        if (previous != null) {
            discardTeacher(previous.teacher);
            clearBossBar(previous, player);
            player.removeStatusEffect(StatusEffects.BLINDNESS);
        }
        World world = player.getWorld();
        PogrebnyakEntity boss = POGREBNYAK.create(world);
        if (boss != null) {
            double bossX = player.getX() + 2;
            float facePlayerYaw = yawToward(bossX, player.getZ(), player.getX(), player.getZ());
            boss.refreshPositionAndAngles(bossX, player.getY(), player.getZ(), facePlayerYaw, 0f);
            boss.setYaw(facePlayerYaw);
            boss.setBodyYaw(facePlayerYaw);
            boss.setHeadYaw(facePlayerYaw);
            boss.setCustomName(Text.literal("§4§lПогребняк — пересдача"));
            boss.setCustomNameVisible(true);
            boss.setAiDisabled(true);
            boss.setInvulnerable(true);
            boss.setBossFight(true);
            world.spawnEntity(boss);
        }
        // Shuffle once so the four-round exam has no duplicate questions.
        List<Question> exam = new ArrayList<>(questions);
        Collections.shuffle(exam, RANDOM);
        exam = new ArrayList<>(exam.subList(0, Math.min(4, exam.size())));
        if (exam.isEmpty()) return;
        long now = player.getServer().getOverworld().getTime();
        active.put(player.getUuid(), new Encounter(exam.get(0), now + TIME_LIMIT_TICKS, boss,
                player.getX(), player.getY(), player.getZ(), true, exam, 0,
                new ServerBossBar(Text.literal("Пересдача: вопрос 1/" + exam.size()), BossBar.Color.RED, BossBar.Style.PROGRESS)));
        Encounter encounter = active.get(player.getUuid());
        encounter.bossBar.addPlayer(player);
        encounter.bossBar.setPercent(1.0f);
        playBossArrival(world, player.getX(), player.getY(), player.getZ());
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.BLINDNESS, ARRIVAL_BLINDNESS_TICKS, 0, false, false, true));
        player.sendMessage(Text.literal("§4§lПогребняк: §cЧетыре вопроса. Ответь на каждый за 1 минуту — иначе незачёт!"), false);
        player.sendMessage(Text.literal("§eВопрос 1/" + exam.size() + ": §f" + exam.get(0).text), false);
    }

    private long nextDelayTicks() {
        int tickRange = (maxIntervalMinutes - minIntervalMinutes) * 20 * 60 + 1;
        return (long)minIntervalMinutes * 20L * 60L + RANDOM.nextInt(tickRange);
    }

    private void loadConfig() {
        // Missing or malformed settings fall back to defaults so the server can still start.
        var path = FabricLoader.getInstance().getConfigDir().resolve("pogrebnyak.json");
        if (!java.nio.file.Files.exists(path)) return;
        try (var reader = java.nio.file.Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            JsonObject config = JsonParser.parseReader(reader).getAsJsonObject();
            if (config.has("disabledPlayers") && config.get("disabledPlayers").isJsonArray()) {
                for (JsonElement element : config.getAsJsonArray("disabledPlayers")) {
                    try { disabledPlayers.add(UUID.fromString(element.getAsString())); } catch (IllegalArgumentException ignored) { }
                }
            }
            int min = config.has("minIntervalMinutes") ? config.get("minIntervalMinutes").getAsInt() : DEFAULT_MIN_INTERVAL_MINUTES;
            int max = config.has("maxIntervalMinutes") ? config.get("maxIntervalMinutes").getAsInt() : DEFAULT_MAX_INTERVAL_MINUTES;
            int escapeChance = config.has("escapeChanceDenominator") ? config.get("escapeChanceDenominator").getAsInt() : DEFAULT_ESCAPE_CHANCE_DENOMINATOR;
            if (escapeChance >= 1 && escapeChance <= MAX_ESCAPE_CHANCE_DENOMINATOR) {
                escapeChanceDenominator = escapeChance;
            }
            if (min >= 1 && min <= max && max <= MAX_INTERVAL_MINUTES) {
                minIntervalMinutes = min;
                maxIntervalMinutes = max;
            }
        } catch (Exception ignored) {
            minIntervalMinutes = DEFAULT_MIN_INTERVAL_MINUTES;
            maxIntervalMinutes = DEFAULT_MAX_INTERVAL_MINUTES;
        }
    }

    private void saveConfig() {
        // Keep all operator settings in one small JSON file in the server config directory.
        var path = FabricLoader.getInstance().getConfigDir().resolve("pogrebnyak.json");
        JsonObject config = new JsonObject();
        config.addProperty("minIntervalMinutes", minIntervalMinutes);
        config.addProperty("maxIntervalMinutes", maxIntervalMinutes);
        config.addProperty("escapeChanceDenominator", escapeChanceDenominator);
        JsonArray disabled = new JsonArray();
        for (UUID uuid : disabledPlayers) disabled.add(uuid.toString());
        config.add("disabledPlayers", disabled);
        try {
            java.nio.file.Files.createDirectories(path.getParent());
            try (var writer = java.nio.file.Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(config, writer);
            }
        } catch (Exception e) {
            throw new IllegalStateException("Не удалось сохранить config/pogrebnyak.json", e);
        }
    }

    private void handleAnswer(ServerPlayerEntity player, String raw) {
        // Ignore chat from players who are not currently being examined.
        Encounter e = active.get(player.getUuid());
        if (e == null) return;
        if (raw == null || raw.isBlank()) return;
        // Easter egg: denominator 100 means one successful roll in one hundred.
        if (normalize(raw).equals("яндекс сервера в опасности") && RANDOM.nextInt(escapeChanceDenominator) == 0) {
            active.remove(player.getUuid());
            discardTeacher(e.teacher);
            player.removeStatusEffect(StatusEffects.BLINDNESS);
            if (e.reexamination) {
                e.bossBar.setPercent(0.0f);
                clearBossBar(e, player);
            }
            playBossDeparture(player.getWorld(), e.x, e.y, e.z);
            player.sendMessage(Text.literal("§aПогребняк встревоженно оглянулся и ушёл проверять сервера Яндекса!"), false);
            return;
        }
        if (!e.question.keywordGroups.isEmpty() && !matchesKeywords(raw, e.question.keywordGroups)) {
            player.sendMessage(Text.literal("§cОтвет пока не засчитан. Попробуй ответить точнее; время ещё идёт."), false);
            return;
        }
        // A correct boss answer advances one round and updates the boss bar without ending the encounter.
        if (e.reexamination && e.round + 1 < e.examQuestions.size()) {
            int nextRound = e.round + 1;
            Question next = e.examQuestions.get(nextRound);
            long now = player.getServer().getOverworld().getTime();
            active.put(player.getUuid(), new Encounter(next, now + TIME_LIMIT_TICKS, e.teacher, e.x, e.y, e.z,
                    true, e.examQuestions, nextRound, e.bossBar));
            e.bossBar.setPercent((float)(e.examQuestions.size() - nextRound) / e.examQuestions.size());
            e.bossBar.setName(Text.literal("Пересдача: вопрос " + (nextRound + 1) + "/" + e.examQuestions.size()));
            player.sendMessage(Text.literal("§aОтвет принят! §eВопрос " + (nextRound + 1) + "/" + e.examQuestions.size() + ": §f" + next.text), false);
            return;
        }
        active.remove(player.getUuid());
        discardTeacher(e.teacher);
        player.removeStatusEffect(StatusEffects.BLINDNESS);
        if (e.reexamination) {
            e.bossBar.setPercent(0.0f);
            playBossDeparture(player.getWorld(), e.x, e.y, e.z);
            clearBossBar(e, player);
        }
        player.sendMessage(Text.literal(e.reexamination ? "§6Пересдача пройдена! Погребняк признаёт вашу победу." : "§aПогребняк принимает ответ и исчезает. Зачёт!"), false);
    }

    private static boolean matchesKeywords(String answer, List<List<String>> groups) {
        // Each outer list is a required concept; alternatives inside a group are interchangeable.
        String normalized = normalize(answer);
        int matchedGroups = 0;
        for (List<String> group : groups) {
            boolean found = false;
            for (String keyword : group) {
                if (normalized.contains(normalize(keyword))) { found = true; break; }
            }
            if (found) matchedGroups++;
        }
        // Up to one missing formulation is tolerated when a question has at least five.
        // Short fixed lists (such as the four compilation stages) require every item.
        int requiredGroups = groups.size() >= 5 ? groups.size() - 1 : groups.size();
        return matchedGroups >= requiredGroups;
    }

    private static String normalize(String value) {
        return value.toLowerCase(Locale.ROOT).replace('ё', 'е').replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
    }

    private List<Question> loadQuestions() {
        // JSON shape: { question, answer?, keywordGroups?: [[synonym, ...], ...] }.
        try (InputStream in = getClass().getResourceAsStream("/data/pogrebnyak/questions/questions.json")) {
            if (in == null) return List.of();
            JsonArray array = JsonParser.parseReader(new java.io.InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray();
            List<Question> result = new ArrayList<>();
            for (JsonElement element : array) {
                JsonObject obj = element.getAsJsonObject();
                String question = obj.get("question").getAsString();
                List<List<String>> keywordGroups = new ArrayList<>();
                if (obj.has("keywordGroups")) {
                    for (JsonElement groupElement : obj.getAsJsonArray("keywordGroups")) {
                        List<String> group = new ArrayList<>();
                        for (JsonElement keyword : groupElement.getAsJsonArray()) group.add(keyword.getAsString());
                        if (!group.isEmpty()) keywordGroups.add(group);
                    }
                }
                String answer = obj.has("answer") ? obj.get("answer").getAsString() : "";
                if (!question.isBlank()) result.add(new Question(question, answer, keywordGroups));
            }
            return result;
        } catch (Exception ex) { return List.of(); }
    }

    private record Question(String text, String answer, List<List<String>> keywordGroups) {}
    private static float yawToward(double fromX, double fromZ, double toX, double toZ) {
        return (float)Math.toDegrees(Math.atan2(-(toX - fromX), toZ - fromZ));
    }

    private static void clearBossBar(Encounter encounter, ServerPlayerEntity player) {
        if (encounter.bossBar != null) encounter.bossBar.removePlayer(player);
    }

    private void discardTeacher(PogrebnyakEntity teacher) {
        if (teacher == null) return;
        pogrebnyakEntities.remove(teacher.getUuid());
        teacher.remove(Entity.RemovalReason.DISCARDED);
    }

    private static void playBossArrival(World world, double x, double y, double z) {
        // Effects are spawned on the server so every nearby client sees and hears them.
        if (!(world instanceof ServerWorld serverWorld)) return;
        BlockPos pos = BlockPos.ofFloored(x, y, z);
        serverWorld.spawnParticles(ParticleTypes.SOUL, x, y + 1, z, 45, 0.8, 1.0, 0.8, 0.04);
        serverWorld.playSound(null, pos, SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.HOSTILE, 0.8f, 0.8f);
    }

    private static void playBossDeparture(World world, double x, double y, double z) {
        if (!(world instanceof ServerWorld serverWorld)) return;
        BlockPos pos = BlockPos.ofFloored(x, y, z);
        serverWorld.spawnParticles(ParticleTypes.PORTAL, x, y + 1, z, 60, 0.6, 1.0, 0.6, 0.25);
        serverWorld.playSound(null, pos, SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.HOSTILE, 0.8f, 0.75f);
    }

    private record Encounter(Question question, long deadline, PogrebnyakEntity teacher, double x, double y, double z,
                             boolean reexamination, List<Question> examQuestions, int round, ServerBossBar bossBar) {}
}
