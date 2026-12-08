package com.egologic.mcextremo.config;

import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.autoconfig.ConfigData;
import me.shedaniel.autoconfig.serializer.GsonConfigSerializer;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

@me.shedaniel.autoconfig.annotation.Config(name = "mcextremo")
public class ModConfig implements ConfigData {

    public enum ConfigChangeStatus {
        APPLIED,
        INVALID_PATH,
        INVALID_VALUE,
        SAVE_FAILED
    }

    public record ConfigChangeResult(ConfigChangeStatus status) {
        public boolean applied() {
            return status == ConfigChangeStatus.APPLIED;
        }
    }

    public Vidas vidas = new Vidas();
    public Baneo baneo = new Baneo();
    public DificultadProgresiva dificultad = new DificultadProgresiva();
    public Mensajes mensajes = new Mensajes();
    public PvPProgramado pvpProgramado = new PvPProgramado();
    public Hardcore hardcore = new Hardcore();
    public Scoreboard scoreboard = new Scoreboard();
    public Zombies zombies = new Zombies();
    public SkillTree skillTree = new SkillTree();
    public Corazones corazones = new Corazones();
    public Mejoras mejoras = new Mejoras();
    public ReviveTrial reviveTrial = new ReviveTrial();
    public EventTrial eventTrial = new EventTrial();
    public DungeonTrial dungeonTrial = new DungeonTrial();
    public TrialDrops trialDrops = new TrialDrops();
    public TrialMutators trialMutators = new TrialMutators();
    public Visuals visuals = new Visuals();
    public MisionesDiarias misionesDiarias = new MisionesDiarias();
    public EventosMundo eventosMundo = new EventosMundo();

    public static class Vidas {
        public int defaultLives = 3;
        public boolean perderEnMuerteNatural = true;
    }

    public static class Baneo {
        public boolean activado = true;
        public String mensaje = "&cHas perdido tus vidas y has sido expulsado del servidor.\n&7Pide a un admin que te revivan con /mce revive <tu_nombre>";
    }

    /** Shared day and player-level progression for hostile pressure. */
    public static class DificultadProgresiva {
        public boolean activada = true;
        /** MCExtremo world day (zero-based) on which the first day-based level begins. */
        public int diaInicio = 4;
        public int diasPorNivel = 16;
        /** Highest online survival/adventure player's level advances progression by one level per this many XP levels. */
        public int nivelesXpPorNivel = 30;
        public int aporteXpMaximo = 3;
        public int nivelMaximo = 6;
        public double vidaPorNivel = 0.10;
        public double danoPorNivel = 0.08;
        public double velocidadPorNivel = 0.005;
        public double alcancePorNivel = 2.0;
        public double armaduraPorNivel = 0.5;
    }

    public static class Mensajes {
        public String perdidaVida = "&e{jugador} &7ha perdido una vida. Le quedan &c{vidas} &7vida(s).";
        public String sinVidas = "&4{jugador} &7se ha quedado sin vidas y ha sido eliminado del servidor.";
        public String vidasRestantes = "&7Tienes &c{vidas} &7vida(s) restantes.";
    }

    public static class PvPProgramado {
        public boolean activado = true;
        public int minutosPvp = 20;
        public int minutosNoPvp = 20;
        public String mensajePvpOn = "&c&lEL PVP SE HA ACTIVADO! &7Cuidado con los demas jugadores.";
        public String mensajePvpOff = "&a&lEL PVP SE HA DESACTIVADO! &7Ya puedes jugar tranquilo.";
    }

    public static class Hardcore {
        public boolean activado = true;
        public boolean primeraEjecucion = true;
        public String difficulty = "HARD";
        public boolean pvp = true;
        public String gamemode = "survival";
        public boolean keepInventory = false;
        public boolean doDaylightCycle = true;
        public boolean doWeatherCycle = true;
    }

    public static class Scoreboard {
        public boolean activado = true;
        public String titulo = "&c&lMCExtremo";
        public float hudScale = 1.0f;
        public float hudOpacity = 0.94f;
        public String lineaSeparador = "&7&m                           ";
    }

    public static class Zombies {
        public Inteligencia inteligencia = new Inteligencia();
        public Agresividad agresividad = new Agresividad();
        public RomperBloques romperBloques = new RomperBloques();
        public ConstruirBloques construirBloques = new ConstruirBloques();
        public Horda horda = new Horda();

        public static class Inteligencia {
            public boolean activado = true;
            public boolean abrirPuertas = true;
            public boolean romperPuertas = true;
            public boolean saltarAlJugador = true;
            public boolean coordinarAtaque = true;
            public int rangoCoordinacion = 15;
        }

        public static class Agresividad {
            public boolean activado = true;
            public boolean escalarPorDias = true;
        }

        public static class RomperBloques {
            public boolean activado = true;
            public int diaInicio = 26;
            public int radio = 3;
            public int tiempoBase = 50;
            public boolean romperSoloBloquesBlandos = true;
            public boolean permitirDestruirContenedores = false;
        }

        public static class ConstruirBloques {
            public boolean activado = true;
            public int diaInicio = 46;
            public int alturaMaxima = 5;
            public int radioBusqueda = 10;
            public int distanciaMinima = 2;
            public int distanciaMaxima = 12;
            public int pausaEntreBloquesTicks = 10;
            public int ticksAtascado = 35;
            public int maxIntentosAtascado = 3;
            public int cooldownFracasoTicks = 120;
            public boolean colocarSoloSiHaySoporte = true;
            public String bloqueConstruccion = "dirt";
        }

        public static class Horda {
            public boolean activado = true;
            public int diaInicio = 4;
            public int radioActivacion = 20;
            public int radioMaximo = 96;
            public int maxGlobal = 35;
            public int cooldownSegundos = 45;

            public int miniMin = 2;
            public int miniMax = 4;
            public int miniDuracion = 30;

            public int hordaMin = 3;
            public int hordaMax = 7;
            public int hordaDuracion = 45;

            public int grandeMin = 6;
            public int grandeMax = 12;
            public int grandeDuracion = 60;

            public int masivaMin = 10;
            public int masivaMax = 18;
            public int masivaDuracion = 75;

            public int extremaMin = 16;
            public int extremaMax = 24;
            public int extremaDuracion = 90;

            public int expMini = 5;
            public int expHorda = 15;
            public int expGrande = 50;
            public int expMasiva = 80;
            public int expExtrema = 120;

            public boolean recompensasActivado = true;
            public int materialesMini = 1;
            public int materialesHorda = 2;
            public int materialesGrande = 4;
            public int materialesMasiva = 5;
            public int materialesExtrema = 7;
            public double corazonChanceMini = 0.08;
            public double corazonChanceHorda = 0.14;
            public double corazonChanceGrande = 0.24;
            public double corazonChanceMasiva = 0.34;
            public double corazonChanceExtrema = 0.45;
        }
    }

    public static class SkillTree {
        public boolean activado = true;
        public int maxPoints = 28;
        public int respecExperienceLevels = 15;
        public int respecCooldownMinutes = 30;
        public boolean activeSkillsEnabled = true;
    }

    public static class Corazones {
        public boolean activado = true;
        public double hpPorCorazon = 2.0;
        public int maxCorazonesPorJugador = 10;
    }

    public static class Mejoras {
        public boolean activado = true;
        public int materialesPorNivel = 4;
        public int multiplicadorAvanzada = 3;
        public int multiplicadorMaxima = 6;
        public int diaMejoraAvanzada = 7;
        public int diaMejoraMaxima = 14;
        public int nivelMaxProteccion = 4;
        public int nivelMaxIrrompibilidad = 3;
        public int nivelMaxFilo = 5;
        public int nivelMaxEficiencia = 5;
        public int nivelMaxPoder = 5;
        public int nivelMaxCargaRapida = 3;
    }

    public static class ReviveTrial {
        public boolean activado = true;
        public boolean trialVoluntarioActivado = true;
        public int trialVoluntarioCooldownMinutos = 30;
        public int vidasAlGanarVoluntario = 1;
        public int vidasAlGanar = 2;
        public boolean banAlFallar = true;
        public String world = "minecraft:the_end";
        public double x = 0.5;
        public double y = 100.0;
        public double z = 0.5;
        public float yaw = 0.0f;
        public float pitch = 0.0f;
        public int radioArena = 42;
        public int oleadas = 5;
        public int maxIntentos = 2;
        public int distanciaEntreIslas = 512;
        public boolean limpiarIslaAlTerminar = true;
        public int preparacionSegundos = 5;
        public int segundosAntesDeRevivir = 8;
        public int zombiesOleada1 = 4;
        public int zombiesOleada2 = 5;
        public int zombiesOleada3 = 7;
        public int zombiesOleada4 = 8;
        public double jefeOleada5VidaExtra = 60.0;
        public double jefeOleada5DanoExtra = 2.5;
        public double jefeOleada5ArmaduraExtra = 6.0;
    }

    public static class EventTrial {
        public boolean activado = true;
        public int radioArena = 80;
        public int oleadas = 6;
        public int vidasAlGanar = 1;
        public int tokensPorJugador = 3;
        public int maxMobsActivos = 120;
        public boolean limpiarArenaAlTerminar = true;
        public int preparacionSegundos = 10;
        public int segundosAntesDeSalir = 8;
        public boolean introActivada = true;
        public int introAltura = 34;
        public int introDuracionTicks = 120;
        public int introRadioSpawn = 12;
        public boolean introHazLuz = true;
        public boolean introCirculoFuego = true;
        public int distanciaEntreArenas = 4096;
        public double x = 0.5;
        public double y = 120.0;
        public double z = 0.5;
    }

    /** Solo, room-based castle Trial. Its arena is generated in an isolated world-grid slot per player. */
    public static class DungeonTrial {
        public boolean activado = true;
        public String world = "minecraft:the_end";
        public double x = 5000.5;
        public double y = 80.0;
        public double z = 5000.5;
        public int distanciaEntreMazmorras = 256;
        public int preparacionSegundos = 5;
        public int enemigosSalaIniciales = 3;
        public int fragmentosAlGanar = 12;
        public double jefeVidaExtra = 100.0;
        public double jefeDanoExtra = 4.0;
        public double jefeArmaduraExtra = 6.0;
    }

    public static class TrialMutators {
        public boolean activado = true;
        public int diaMinimo = 7;
        public int fragmentosBonus = 3;
    }

    public static class TrialDrops {
        public boolean activados = true;
        public double probabilidadMob = 0.15;
        public double probabilidadElite = 0.50;
        public double probabilidadJefe = 1.0;
        public int fragmentosMobMin = 1;
        public int fragmentosMobMax = 1;
        public int fragmentosEliteMin = 1;
        public int fragmentosEliteMax = 2;
        public int fragmentosJefe = 8;
    }

    public static class Visuals {
        public boolean enableBossIntroAnimations = true;
        public boolean enableTrialScreenEffects = true;
        public boolean enableHordeVisualEffects = true;
        public int bossIntroDurationTicks = 80;
        public int phaseTransitionDurationTicks = 60;
        public int bossDeathDurationTicks = 60;
        public int maxVisualParticlesPerTick = 80;
    }

    public static class MisionesDiarias {
        public boolean activado = true;
        public int misionesPorDia = 3;
        public boolean resetAlCambioDia = true;
        public boolean rerollGratis = true;
        public boolean contratoSemanalActivado = true;
    }

    public static class EventosMundo {
        public boolean activado = true;
        public int diaMinimoAutomatico = 7;
        public int cooldownEntreEventosMinutos = 90;
        public int checkCadaMinutos = 20;
        public int cuentaRegresivaMinutos = 5;
        public float probabilidadEvento = 0.35f;
        public int amenazaInicial = 0;
        public int amenazaPorFallo = 8;
        public int amenazaReducidaVictoria = 6;
        public int radioEventoRegional = 96;
        public int maxParticipantesEscalado = 6;
        public int maxMobsRegional = 48;
        public int maxMobsGlobal = 68;
        public boolean terrenoTemporal = true;
        public boolean eclipseActivado = true;
        public boolean tormentaActivado = true;
        public boolean horaCazaActivado = false;
        public boolean lunaCorruptaActivado = true;
        public boolean brechaVacioActivada = true;
        public boolean asedioRefugioActivado = true;
        public boolean caceriaHeraldoActivada = true;
        public boolean lluviaFragmentosActivada = true;
        public boolean invasionInfernalActivada = true;
        public boolean convergenciaEndActivada = true;
    }

    private static ModConfig instance;

    public static void register() {
        AutoConfig.register(ModConfig.class, GsonConfigSerializer::new);
        instance = AutoConfig.getConfigHolder(ModConfig.class).getConfig();
        validate();
    }

    public static ModConfig get() {
        if (instance == null) {
            instance = AutoConfig.getConfigHolder(ModConfig.class).getConfig();
        }
        return instance;
    }

    public static void reload() {
        ModConfig previous = instance;
        try {
            var holder = AutoConfig.getConfigHolder(ModConfig.class);
            holder.load();
            ModConfig loaded = holder.getConfig();
            if (loaded == null) throw new IllegalStateException("AutoConfig devolvio una configuracion nula");
            instance = loaded;
            validate();
        } catch (RuntimeException e) {
            instance = previous;
            com.egologic.mcextremo.MCExtremo.LOGGER.error("No se pudo validar la configuracion; se conserva la configuracion activa.", e);
            throw e;
        }
    }

    public static void validate() {
        ModConfig config = get();
        ensureSections(config);
        config.vidas.defaultLives = Math.max(1, config.vidas.defaultLives);
        config.dificultad.diaInicio = clamp(config.dificultad.diaInicio, 0, 36500);
        config.dificultad.diasPorNivel = clamp(config.dificultad.diasPorNivel, 1, 3650);
        config.dificultad.nivelesXpPorNivel = clamp(config.dificultad.nivelesXpPorNivel, 1, 1000);
        config.dificultad.aporteXpMaximo = clamp(config.dificultad.aporteXpMaximo, 0, 6);
        config.dificultad.nivelMaximo = clamp(config.dificultad.nivelMaximo, 0, 6);
        config.dificultad.aporteXpMaximo = Math.min(config.dificultad.aporteXpMaximo, config.dificultad.nivelMaximo);
        config.dificultad.vidaPorNivel = finiteClamp(config.dificultad.vidaPorNivel, 0.0, 1.0, 0.10);
        config.dificultad.danoPorNivel = finiteClamp(config.dificultad.danoPorNivel, 0.0, 1.0, 0.08);
        config.dificultad.velocidadPorNivel = finiteClamp(config.dificultad.velocidadPorNivel, 0.0, 0.05, 0.005);
        config.dificultad.alcancePorNivel = finiteClamp(config.dificultad.alcancePorNivel, 0.0, 16.0, 2.0);
        config.dificultad.armaduraPorNivel = finiteClamp(config.dificultad.armaduraPorNivel, 0.0, 4.0, 0.5);
        config.scoreboard.hudScale = Float.isFinite(config.scoreboard.hudScale) ? Math.max(.6f, Math.min(1.5f, config.scoreboard.hudScale)) : 1f;
        config.scoreboard.hudOpacity = Float.isFinite(config.scoreboard.hudOpacity) ? Math.max(.65f, Math.min(1f, config.scoreboard.hudOpacity)) : .94f;

        config.pvpProgramado.minutosPvp = Math.max(1, config.pvpProgramado.minutosPvp);
        config.pvpProgramado.minutosNoPvp = Math.max(1, config.pvpProgramado.minutosNoPvp);

        config.zombies.romperBloques.diaInicio = Math.max(1, config.zombies.romperBloques.diaInicio);
        config.zombies.romperBloques.radio = clamp(config.zombies.romperBloques.radio, 1, 8);
        config.zombies.romperBloques.tiempoBase = clamp(config.zombies.romperBloques.tiempoBase, 10, 200);

        ModConfig.Zombies.ConstruirBloques build = config.zombies.construirBloques;
        build.diaInicio = Math.max(1, build.diaInicio);
        build.alturaMaxima = clamp(build.alturaMaxima, 1, 8);
        build.radioBusqueda = clamp(build.radioBusqueda, 4, 24);
        build.distanciaMinima = clamp(build.distanciaMinima, 1, 6);
        build.distanciaMaxima = clamp(build.distanciaMaxima, build.distanciaMinima + 1, 24);
        build.pausaEntreBloquesTicks = clamp(build.pausaEntreBloquesTicks, 4, 40);
        build.ticksAtascado = clamp(build.ticksAtascado, 10, 120);
        build.maxIntentosAtascado = clamp(build.maxIntentosAtascado, 1, 8);
        build.cooldownFracasoTicks = clamp(build.cooldownFracasoTicks, 20, 600);

        ModConfig.Zombies.Horda horda = config.zombies.horda;
        horda.diaInicio = Math.max(1, horda.diaInicio);
        horda.radioActivacion = clamp(horda.radioActivacion, 8, 64);
        horda.radioMaximo = clamp(horda.radioMaximo, horda.radioActivacion, 192);
        horda.maxGlobal = clamp(horda.maxGlobal, 1, 150);
        horda.cooldownSegundos = clamp(horda.cooldownSegundos, 5, 600);
        horda.miniMax = Math.max(horda.miniMin, horda.miniMax);
        horda.hordaMax = Math.max(horda.hordaMin, horda.hordaMax);
        horda.grandeMax = Math.max(horda.grandeMin, horda.grandeMax);
        horda.masivaMax = Math.max(horda.masivaMin, horda.masivaMax);
        horda.extremaMax = Math.max(horda.extremaMin, horda.extremaMax);
        horda.materialesMini = Math.max(0, horda.materialesMini);
        horda.materialesHorda = Math.max(0, horda.materialesHorda);
        horda.materialesGrande = Math.max(0, horda.materialesGrande);
        horda.materialesMasiva = Math.max(0, horda.materialesMasiva);
        horda.materialesExtrema = Math.max(0, horda.materialesExtrema);

        config.skillTree.maxPoints = clamp(config.skillTree.maxPoints, 8, 64);
        config.skillTree.respecExperienceLevels = clamp(config.skillTree.respecExperienceLevels, 0, 100);
        config.skillTree.respecCooldownMinutes = clamp(config.skillTree.respecCooldownMinutes, 0, 1440);
        config.trialMutators.diaMinimo = Math.max(0, config.trialMutators.diaMinimo);
        config.trialMutators.fragmentosBonus = clamp(config.trialMutators.fragmentosBonus, 0, 32);
        config.trialDrops.probabilidadMob = finiteClamp(config.trialDrops.probabilidadMob, 0.0, 1.0, 0.15);
        config.trialDrops.probabilidadElite = finiteClamp(config.trialDrops.probabilidadElite, 0.0, 1.0, 0.50);
        config.trialDrops.probabilidadJefe = finiteClamp(config.trialDrops.probabilidadJefe, 0.0, 1.0, 1.0);
        config.trialDrops.fragmentosMobMin = clamp(config.trialDrops.fragmentosMobMin, 1, 16);
        config.trialDrops.fragmentosMobMax = clamp(config.trialDrops.fragmentosMobMax, config.trialDrops.fragmentosMobMin, 32);
        config.trialDrops.fragmentosEliteMin = clamp(config.trialDrops.fragmentosEliteMin, 1, 32);
        config.trialDrops.fragmentosEliteMax = clamp(config.trialDrops.fragmentosEliteMax, config.trialDrops.fragmentosEliteMin, 64);
        config.trialDrops.fragmentosJefe = clamp(config.trialDrops.fragmentosJefe, 0, 64);
        config.misionesDiarias.misionesPorDia = clamp(config.misionesDiarias.misionesPorDia, 1, 6);
        config.eventosMundo.cooldownEntreEventosMinutos = clamp(config.eventosMundo.cooldownEntreEventosMinutos, 5, 1440);
        config.eventosMundo.checkCadaMinutos = clamp(config.eventosMundo.checkCadaMinutos, 1, 120);
        config.eventosMundo.cuentaRegresivaMinutos = clamp(config.eventosMundo.cuentaRegresivaMinutos, 1, 10);
        config.eventosMundo.probabilidadEvento = (float) Math.max(0.0, Math.min(1.0, config.eventosMundo.probabilidadEvento));
        config.eventosMundo.amenazaInicial = clamp(config.eventosMundo.amenazaInicial, 0, 100);
        config.eventosMundo.amenazaPorFallo = clamp(config.eventosMundo.amenazaPorFallo, 1, 25);
        config.eventosMundo.amenazaReducidaVictoria = clamp(config.eventosMundo.amenazaReducidaVictoria, 1, 20);
        config.eventosMundo.radioEventoRegional = clamp(config.eventosMundo.radioEventoRegional, 48, 192);
        config.eventosMundo.maxParticipantesEscalado = clamp(config.eventosMundo.maxParticipantesEscalado, 1, 12);
        config.eventosMundo.maxMobsRegional = clamp(config.eventosMundo.maxMobsRegional, 12, 120);
        config.eventosMundo.maxMobsGlobal = clamp(config.eventosMundo.maxMobsGlobal, 20, 160);
        config.eventosMundo.diaMinimoAutomatico = clamp(config.eventosMundo.diaMinimoAutomatico, 0, 36500);
        if (isSame(horda.corazonChanceMini, 0.02)) horda.corazonChanceMini = 0.08;
        if (isSame(horda.corazonChanceHorda, 0.05)) horda.corazonChanceHorda = 0.14;
        if (isSame(horda.corazonChanceGrande, 0.10)) horda.corazonChanceGrande = 0.24;
        if (isSame(horda.corazonChanceMasiva, 0.16)) horda.corazonChanceMasiva = 0.34;
        if (isSame(horda.corazonChanceExtrema, 0.25)) horda.corazonChanceExtrema = 0.45;
        horda.corazonChanceMini = clampDouble(horda.corazonChanceMini, 0.0, 1.0);
        horda.corazonChanceHorda = clampDouble(horda.corazonChanceHorda, 0.0, 1.0);
        horda.corazonChanceGrande = clampDouble(horda.corazonChanceGrande, 0.0, 1.0);
        horda.corazonChanceMasiva = clampDouble(horda.corazonChanceMasiva, 0.0, 1.0);
        horda.corazonChanceExtrema = clampDouble(horda.corazonChanceExtrema, 0.0, 1.0);

        config.corazones.hpPorCorazon = clampDouble(config.corazones.hpPorCorazon, 1.0, 20.0);
        config.corazones.maxCorazonesPorJugador = clamp(config.corazones.maxCorazonesPorJugador, 0, 50);

        config.mejoras.materialesPorNivel = clamp(config.mejoras.materialesPorNivel, 1, 64);
        config.mejoras.multiplicadorAvanzada = clamp(config.mejoras.multiplicadorAvanzada, 2, 8);
        config.mejoras.multiplicadorMaxima = clamp(config.mejoras.multiplicadorMaxima, config.mejoras.multiplicadorAvanzada + 1, 12);
        config.mejoras.diaMejoraAvanzada = clamp(config.mejoras.diaMejoraAvanzada, 0, 1000);
        config.mejoras.diaMejoraMaxima = clamp(config.mejoras.diaMejoraMaxima, config.mejoras.diaMejoraAvanzada, 1000);
        config.mejoras.nivelMaxProteccion = clamp(config.mejoras.nivelMaxProteccion, 1, 10);
        config.mejoras.nivelMaxIrrompibilidad = clamp(config.mejoras.nivelMaxIrrompibilidad, 1, 10);
        config.mejoras.nivelMaxFilo = clamp(config.mejoras.nivelMaxFilo, 1, 10);
        config.mejoras.nivelMaxEficiencia = clamp(config.mejoras.nivelMaxEficiencia, 1, 10);
        config.mejoras.nivelMaxPoder = clamp(config.mejoras.nivelMaxPoder, 1, 10);
        config.mejoras.nivelMaxCargaRapida = clamp(config.mejoras.nivelMaxCargaRapida, 1, 5);

        config.reviveTrial.trialVoluntarioCooldownMinutos = clamp(config.reviveTrial.trialVoluntarioCooldownMinutos, 1, 1440);
        config.reviveTrial.vidasAlGanarVoluntario = clamp(config.reviveTrial.vidasAlGanarVoluntario, 1, config.vidas.defaultLives);
        config.reviveTrial.vidasAlGanar = clamp(config.reviveTrial.vidasAlGanar, Math.min(2, config.vidas.defaultLives), config.vidas.defaultLives);
        config.reviveTrial.radioArena = clamp(config.reviveTrial.radioArena, 40, 72);
        config.reviveTrial.oleadas = 5;
        config.reviveTrial.maxIntentos = clamp(config.reviveTrial.maxIntentos, 1, 5);
        config.reviveTrial.distanciaEntreIslas = clamp(config.reviveTrial.distanciaEntreIslas, 128, 4096);
        config.reviveTrial.preparacionSegundos = clamp(config.reviveTrial.preparacionSegundos, 1, 30);
        config.reviveTrial.segundosAntesDeRevivir = clamp(config.reviveTrial.segundosAntesDeRevivir, 1, 60);
        if (config.reviveTrial.zombiesOleada1 == 5
            && config.reviveTrial.zombiesOleada2 == 7
            && config.reviveTrial.zombiesOleada3 == 9
            && config.reviveTrial.zombiesOleada4 == 11) {
            config.reviveTrial.zombiesOleada1 = 4;
            config.reviveTrial.zombiesOleada2 = 5;
            config.reviveTrial.zombiesOleada3 = 7;
            config.reviveTrial.zombiesOleada4 = 8;
        }
        if (isSame(config.reviveTrial.jefeOleada5VidaExtra, 80.0)) {
            config.reviveTrial.jefeOleada5VidaExtra = 60.0;
        }
        if (isSame(config.reviveTrial.jefeOleada5DanoExtra, 4.0)) {
            config.reviveTrial.jefeOleada5DanoExtra = 2.5;
        }
        if (isSame(config.reviveTrial.jefeOleada5ArmaduraExtra, 8.0)) {
            config.reviveTrial.jefeOleada5ArmaduraExtra = 6.0;
        }
        config.reviveTrial.zombiesOleada1 = clamp(config.reviveTrial.zombiesOleada1, 1, 30);
        config.reviveTrial.zombiesOleada2 = clamp(config.reviveTrial.zombiesOleada2, 1, 40);
        config.reviveTrial.zombiesOleada3 = clamp(config.reviveTrial.zombiesOleada3, 1, 50);
        config.reviveTrial.zombiesOleada4 = clamp(config.reviveTrial.zombiesOleada4, 1, 60);
        config.reviveTrial.jefeOleada5VidaExtra = clampDouble(config.reviveTrial.jefeOleada5VidaExtra, 20.0, 400.0);
        config.reviveTrial.jefeOleada5DanoExtra = clampDouble(config.reviveTrial.jefeOleada5DanoExtra, 0.0, 30.0);
        config.reviveTrial.jefeOleada5ArmaduraExtra = clampDouble(config.reviveTrial.jefeOleada5ArmaduraExtra, 0.0, 30.0);

        config.eventTrial.radioArena = clamp(config.eventTrial.radioArena, 60, 120);
        config.eventTrial.oleadas = 6;
        config.eventTrial.vidasAlGanar = clamp(config.eventTrial.vidasAlGanar, 1, config.vidas.defaultLives);
        config.eventTrial.tokensPorJugador = clamp(config.eventTrial.tokensPorJugador, 1, 8);
        if (config.eventTrial.maxMobsActivos == 90) {
            config.eventTrial.maxMobsActivos = 120;
        }
        config.eventTrial.maxMobsActivos = clamp(config.eventTrial.maxMobsActivos, 30, 160);
        config.eventTrial.preparacionSegundos = clamp(config.eventTrial.preparacionSegundos, 3, 60);
        config.eventTrial.segundosAntesDeSalir = clamp(config.eventTrial.segundosAntesDeSalir, 3, 60);
        config.eventTrial.introAltura = clamp(config.eventTrial.introAltura, 12, 80);
        config.eventTrial.introDuracionTicks = clamp(config.eventTrial.introDuracionTicks, 40, 240);
        config.eventTrial.introRadioSpawn = clamp(config.eventTrial.introRadioSpawn, 6, 32);
        config.eventTrial.distanciaEntreArenas = clamp(config.eventTrial.distanciaEntreArenas, 512, 20000);

        config.dungeonTrial.distanciaEntreMazmorras = clamp(config.dungeonTrial.distanciaEntreMazmorras, 192, 1024);
        config.dungeonTrial.preparacionSegundos = clamp(config.dungeonTrial.preparacionSegundos, 2, 30);
        config.dungeonTrial.enemigosSalaIniciales = clamp(config.dungeonTrial.enemigosSalaIniciales, 2, 8);
        config.dungeonTrial.fragmentosAlGanar = clamp(config.dungeonTrial.fragmentosAlGanar, 0, 64);
        config.dungeonTrial.x = finiteClamp(config.dungeonTrial.x, -29_999_984.0, 29_999_984.0, 5000.5);
        config.dungeonTrial.y = finiteClamp(config.dungeonTrial.y, -2032.0, 2032.0, 80.0);
        config.dungeonTrial.z = finiteClamp(config.dungeonTrial.z, -29_999_984.0, 29_999_984.0, 5000.5);
        config.dungeonTrial.jefeVidaExtra = clampDouble(config.dungeonTrial.jefeVidaExtra, 20.0, 1000.0);
        config.dungeonTrial.jefeDanoExtra = clampDouble(config.dungeonTrial.jefeDanoExtra, 0.0, 40.0);
        config.dungeonTrial.jefeArmaduraExtra = clampDouble(config.dungeonTrial.jefeArmaduraExtra, 0.0, 30.0);

        config.visuals.bossIntroDurationTicks = clamp(config.visuals.bossIntroDurationTicks, 20, 160);
        config.visuals.phaseTransitionDurationTicks = clamp(config.visuals.phaseTransitionDurationTicks, 20, 160);
        config.visuals.bossDeathDurationTicks = clamp(config.visuals.bossDeathDurationTicks, 20, 160);
        config.visuals.maxVisualParticlesPerTick = clamp(config.visuals.maxVisualParticlesPerTick, 10, 200);
        config.misionesDiarias.misionesPorDia = clamp(config.misionesDiarias.misionesPorDia, 1, 5);
        config.eventosMundo.cooldownEntreEventosMinutos = clamp(config.eventosMundo.cooldownEntreEventosMinutos, 5, 1440);
        config.eventosMundo.checkCadaMinutos = clamp(config.eventosMundo.checkCadaMinutos, 1, 120);
        config.eventosMundo.probabilidadEvento = (float) clampDouble(config.eventosMundo.probabilidadEvento, 0.0, 1.0);
    }

    private static void ensureSections(ModConfig config) {
        if (config.vidas == null) config.vidas = new Vidas();
        if (config.baneo == null) config.baneo = new Baneo();
        if (config.dificultad == null) config.dificultad = new DificultadProgresiva();
        if (config.mensajes == null) config.mensajes = new Mensajes();
        if (config.pvpProgramado == null) config.pvpProgramado = new PvPProgramado();
        if (config.hardcore == null) config.hardcore = new Hardcore();
        if (config.scoreboard == null) config.scoreboard = new Scoreboard();
        if (config.zombies == null) config.zombies = new Zombies();
        if (config.skillTree == null) config.skillTree = new SkillTree();
        if (config.corazones == null) config.corazones = new Corazones();
        if (config.mejoras == null) config.mejoras = new Mejoras();
        if (config.reviveTrial == null) config.reviveTrial = new ReviveTrial();
        if (config.eventTrial == null) config.eventTrial = new EventTrial();
        if (config.dungeonTrial == null) config.dungeonTrial = new DungeonTrial();
        if (config.trialDrops == null) config.trialDrops = new TrialDrops();
        if (config.trialMutators == null) config.trialMutators = new TrialMutators();
        if (config.visuals == null) config.visuals = new Visuals();
        if (config.misionesDiarias == null) config.misionesDiarias = new MisionesDiarias();
        if (config.eventosMundo == null) config.eventosMundo = new EventosMundo();

        if (config.zombies.inteligencia == null) config.zombies.inteligencia = new Zombies.Inteligencia();
        if (config.zombies.agresividad == null) config.zombies.agresividad = new Zombies.Agresividad();
        if (config.zombies.romperBloques == null) config.zombies.romperBloques = new Zombies.RomperBloques();
        if (config.zombies.construirBloques == null) config.zombies.construirBloques = new Zombies.ConstruirBloques();
        if (config.zombies.horda == null) config.zombies.horda = new Zombies.Horda();
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static double clampDouble(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private static double finiteClamp(double value, double min, double max, double fallback) {
        return Double.isFinite(value) ? clampDouble(value, min, max) : fallback;
    }

    private static boolean isSame(double value, double expected) {
        return Math.abs(value - expected) < 0.0001;
    }

    public static Map<String, String> getAllConfig() {
        Map<String, String> result = new LinkedHashMap<>();
        flattenObject("", get(), result, Collections.newSetFromMap(new IdentityHashMap<>()));
        return result;
    }

    private static void flattenObject(String prefix, Object obj, Map<String, String> result, Set<Object> ancestors) {
        if (obj == null || !ancestors.add(obj)) return;
        try {
            for (Field field : obj.getClass().getDeclaredFields()) {
                // The static instance points back to the root; it is not a setting.
                if (!isEditableConfigField(field)) continue;
                try {
                    field.setAccessible(true);
                    Object value = field.get(obj);
                    String key = prefix.isEmpty() ? field.getName() : prefix + "." + field.getName();
                    if (value == null || isPrimitiveOrString(value)) {
                        result.put(key, String.valueOf(value));
                    } else if (isConfigClass(value)) {
                        flattenObject(key, value, result, ancestors);
                    }
                } catch (IllegalAccessException e) {
                    com.egologic.mcextremo.MCExtremo.LOGGER.warn("No se pudo leer el campo de configuracion " + field.getName(), e);
                }
            }
        } finally {
            ancestors.remove(obj);
        }
    }

    public static String getConfigValue(String path) {
        if (path == null || path.isBlank()) return null;
        String[] parts = path.split("\\.", -1);
        Object current = get();
        for (String part : parts) {
            if (part.isBlank() || !isConfigClass(current)) return null;
            Field field = findField(current.getClass(), part);
            if (field == null) return null;
            try {
                field.setAccessible(true);
                current = field.get(current);
            } catch (IllegalAccessException e) {
                com.egologic.mcextremo.MCExtremo.LOGGER.warn("No se pudo leer la ruta de configuracion " + path, e);
                return null;
            }
        }
        return current != null && isPrimitiveOrString(current) ? String.valueOf(current) : null;
    }

    /** Returns a stable editor type name for a flattened config path. */
    public static String getConfigValueType(String path) {
        if (path == null || path.isBlank()) return null;
        String[] parts = path.split("\\.", -1);
        Object current = get();
        for (int i = 0; i < parts.length; i++) {
            if (parts[i].isBlank() || !isConfigClass(current)) return null;
            Field field = findField(current.getClass(), parts[i]);
            if (field == null) return null;
            if (i == parts.length - 1) {
                Class<?> type = field.getType();
                if (type == boolean.class || type == Boolean.class) return "boolean";
                if (type == int.class || type == Integer.class) return "int";
                if (type == long.class || type == Long.class) return "long";
                if (type == float.class || type == Float.class) return "float";
                if (type == double.class || type == Double.class) return "double";
                if (type == String.class) return "string";
                return null;
            }
            try {
                field.setAccessible(true);
                current = field.get(current);
            } catch (IllegalAccessException e) {
                return null;
            }
        }
        return null;
    }

    public static ConfigChangeResult setConfigValue(String path, String value) {
        if (path == null || path.isBlank() || value == null) {
            return new ConfigChangeResult(ConfigChangeStatus.INVALID_PATH);
        }
        String[] parts = path.split("\\.", -1);
        for (String part : parts) {
            if (part.isBlank()) return new ConfigChangeResult(ConfigChangeStatus.INVALID_PATH);
        }
        Object current = get();
        for (int i = 0; i < parts.length - 1; i++) {
            if (current == null || !isConfigClass(current)) {
                return new ConfigChangeResult(ConfigChangeStatus.INVALID_PATH);
            }
            Field field = findField(current.getClass(), parts[i]);
            if (field == null) return new ConfigChangeResult(ConfigChangeStatus.INVALID_PATH);
            try {
                field.setAccessible(true);
                current = field.get(current);
            } catch (IllegalAccessException e) {
                return new ConfigChangeResult(ConfigChangeStatus.INVALID_PATH);
            }
        }
        if (current == null || !isConfigClass(current)) {
            return new ConfigChangeResult(ConfigChangeStatus.INVALID_PATH);
        }
        Field field = findField(current.getClass(), parts[parts.length - 1]);
        if (field == null || Modifier.isStatic(field.getModifiers()) || Modifier.isFinal(field.getModifiers())) {
            return new ConfigChangeResult(ConfigChangeStatus.INVALID_PATH);
        }

        Object parsedValue;
        try {
            field.setAccessible(true);
            parsedValue = parseConfigValue(field.getType(), value);
        } catch (IllegalArgumentException e) {
            return new ConfigChangeResult(ConfigChangeStatus.INVALID_VALUE);
        }

        Object previousValue;
        try {
            previousValue = field.get(current);
        } catch (IllegalAccessException e) {
            return new ConfigChangeResult(ConfigChangeStatus.INVALID_PATH);
        }

        try {
            field.set(current, parsedValue);
            validate();
            AutoConfig.getConfigHolder(ModConfig.class).save();
            return new ConfigChangeResult(ConfigChangeStatus.APPLIED);
        } catch (Exception e) {
            try {
                field.set(current, previousValue);
                validate();
            } catch (Exception rollbackError) {
                e.addSuppressed(rollbackError);
            }
            com.egologic.mcextremo.MCExtremo.LOGGER.error("No se pudo aplicar la configuracion " + path, e);
            return new ConfigChangeResult(ConfigChangeStatus.SAVE_FAILED);
        }
    }

    private static Object parseConfigValue(Class<?> type, String value) {
        String trimmed = value.trim();
        if (type == boolean.class || type == Boolean.class) {
            if ("true".equalsIgnoreCase(trimmed)) return true;
            if ("false".equalsIgnoreCase(trimmed)) return false;
            throw new IllegalArgumentException("Valor booleano invalido");
        }
        if (type == int.class || type == Integer.class) return Integer.parseInt(trimmed);
        if (type == double.class || type == Double.class) return Double.parseDouble(trimmed);
        if (type == float.class || type == Float.class) return Float.parseFloat(trimmed);
        if (type == long.class || type == Long.class) return Long.parseLong(trimmed);
        if (type == String.class) return value;
        throw new IllegalArgumentException("Tipo de configuracion no editable");
    }

    private static Field findField(Class<?> clazz, String name) {
        while (clazz != null && clazz != Object.class) {
            try {
                Field field = clazz.getDeclaredField(name);
                return isEditableConfigField(field) ? field : null;
            } catch (NoSuchFieldException e) {
                clazz = clazz.getSuperclass();
            }
        }
        return null;
    }

    private static boolean isEditableConfigField(Field field) {
        int modifiers = field.getModifiers();
        return Modifier.isPublic(modifiers) && !Modifier.isStatic(modifiers)
            && !Modifier.isFinal(modifiers) && !field.isSynthetic();
    }

    private static boolean isPrimitiveOrString(Object obj) {
        return obj instanceof String || obj instanceof Number || obj instanceof Boolean;
    }

    private static boolean isConfigClass(Object obj) {
        if (obj instanceof ModConfig) return true;
        if (obj == null) return false;
        String name = obj.getClass().getName();
        return name.contains("ModConfig$");
    }
}
