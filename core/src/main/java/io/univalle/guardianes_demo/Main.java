package io.univalle.guardianes_demo;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;

/**
 * GUARDIAN DE LA FABRICA - Juego de plataformas
 *
 * HISTORIA:
 *   La fabrica se apago y las maquinas dejaron de girar. Tu eres el Guardian:
 *   debes recoger todos los engranajes de cada seccion, esquivar el vapor,
 *   saltar sobre los robots de chatarra y cruzar la puerta de salida para
 *   volver a encender la fabrica.
 *
 * REGLAS:
 *   - Cada nivel tiene engranajes. La puerta se abre cuando los juntas TODOS.
 *   - Tienes 3 vidas. Pierdes una al tocar un robot de lado o el vapor.
 *   - Saltando SOBRE un robot lo eliminas (+100 puntos).
 *   - Engranaje = +10 puntos. Al terminar el nivel hay bonus por rapidez.
 *   - 3 niveles. El mejor puntaje se guarda en el dispositivo.
 *
 * CONTROLES:
 *   Flechas o A / D = mover, W / ESPACIO / flecha arriba = saltar,
 *   S / flecha abajo = agacharse, M = musica, R = reiniciar nivel,
 *   ENTER o tocar la pantalla = continuar en los menus.
 */
public class Main extends ApplicationAdapter {

    // =====================================================
    // TAMAÑO DEL MUNDO
    // =====================================================
    private static final int ANCHO_MUNDO = 1820;
    private static final int ALTO_MUNDO = 1040;

    // =====================================================
    // ESTADOS DEL JUEGO
    // =====================================================
    private static final int ESTADO_MENU = 0;
    private static final int ESTADO_JUGANDO = 1;
    private static final int ESTADO_NIVEL_COMPLETO = 2;
    private static final int ESTADO_GAME_OVER = 3;
    private static final int ESTADO_FIN = 4;

    private int estado = ESTADO_MENU;
    private float tiempoEstado = 0;   // segundos que lleva el estado actual

    // =====================================================
    // SUELO Y BLOQUES
    // =====================================================
    private static final float SUELO_Y = 270;
    private static final float TAM_BLOQUE = 100;
    private static final float AJUSTE_PIES = 20;

    // =====================================================
    // CAJA DE COLISION DEL PERSONAJE
    // =====================================================
    private static final float MARGEN_X = 20;
    private static final float ALTO_HITBOX = 150;

    // =====================================================
    // CONFIGURACION DEL JUEGO
    // =====================================================
    private static final int TOTAL_NIVELES = 3;
    private static final int VIDAS_INICIALES = 3;
    private static final float INICIO_X = 100;
    private static final float TIEMPO_INVULNERABLE = 2.5f;

    private static final float ANCHO_ENEMIGO = 80;
    private static final float ALTO_ENEMIGO = 80;
    private static final float TAM_ENGRANAJE = 60;

    // El vapor funciona en ciclos: T_ON segundos activo, T_OFF apagado
    private static final float T_VAPOR_ON = 1.3f;
    private static final float T_VAPOR_OFF = 1.7f;

    // =====================================================
    // CLASES AUXILIARES
    // =====================================================

    // Robot de chatarra que patrulla entre minX y maxX
    private static class Enemigo {
        Rectangle caja;
        float minX;
        float maxX;
        float velocidad;
        int direccion = 1;
        boolean vivo = true;

        Enemigo(float minX, float maxX, float y, float velocidad) {
            this.caja = new Rectangle(minX, y, ANCHO_ENEMIGO, ALTO_ENEMIGO);
            this.minX = minX;
            this.maxX = maxX;
            this.velocidad = velocidad;
        }
    }

    // Chorro de vapor en el suelo (peligro intermitente)
    private static class Vapor {
        Rectangle zona;
        float fase;

        Vapor(float x, float fase) {
            this.zona = new Rectangle(x, SUELO_Y, 50, 140);
            this.fase = fase;
        }
    }

    // =====================================================
    // OBJETOS DE DIBUJO
    // =====================================================
    private SpriteBatch batch;
    private OrthographicCamera camera;
    private FitViewport viewport;

    // =====================================================
    // RECURSOS GRÁFICOS
    // =====================================================
    private Texture fondo;

    private Texture[] personajeWalk;
    private Texture[] personajeJump;
    private Texture[] personajeCrouch;

    private TextureRegion[] bloques;

    private Texture personajeActual;

    // Texturas creadas por codigo (no necesitan archivos)
    private Texture texturaEngranaje;
    private Texture texturaEnemigo;
    private Texture texturaVapor;
    private Texture pixelBlanco;

    private BitmapFont fuente;
    private GlyphLayout medidor = new GlyphLayout();
    private Color colorTexto = new Color(1f, 1f, 1f, 1f);

    // -----------------------------------------------------
    // Botones táctiles
    // -----------------------------------------------------
    private Texture btnIzquierdaActivo;
    private Texture btnIzquierdaInactivo;
    private Texture btnDerechaActivo;
    private Texture btnDerechaInactivo;
    private Texture btnArribaActivo;
    private Texture btnArribaInactivo;
    private Texture btnAbajoActivo;
    private Texture btnAbajoInactivo;

    private Rectangle rectBtnIzquierda;
    private Rectangle rectBtnDerecha;
    private Rectangle rectBtnArriba;
    private Rectangle rectBtnAbajo;
    private Rectangle rectBtnMusica;

    private boolean botonIzquierdaActivo = false;
    private boolean botonDerechaActivo = false;
    private boolean botonArribaActivo = false;
    private boolean botonAbajoActivo = false;

    private boolean arribaPresionadoAnterior = false;
    private boolean[] tocadoAntes = new boolean[10];
    private Vector3 tempCoords = new Vector3();

    // =====================================================
    // AUDIO
    // =====================================================
    private Music musica;
    private Sound sonidoSalto;
    private Sound sonidoEngranaje;
    private Sound sonidoGolpe;
    private Sound sonidoVictoria;
    private Sound sonidoDanio;
    private Sound sonidoPisoton;
    private Sound sonidoPuerta;
    private Sound sonidoGameOver;

    private boolean musicaActivada = true;

    // =====================================================
    // PERSONAJE
    // =====================================================
    private float posXPersonaje = INICIO_X;
    private float posYPersonaje = SUELO_Y;

    private float ancho = 125;
    private float altoNormal = 175;
    private float altoCrouch = 175;

    private float velocidadMovimiento = 200f;
    private static final float FACTOR_AGACHADO = 0.5f;

    private Rectangle hitbox = new Rectangle();

    private static final float GRAVEDAD = -1000f;
    // Con 600 el salto llega a 180 de alto: sube un bloque (100) pero no dos
    private static final float VELOCIDAD_SALTO = 600f;
    private static final float VELOCIDAD_REBOTE = 450f;

    private float velocidadY = 0f;
    private boolean enSuelo = true;
    private boolean enSueloAnterior = true;

    private boolean estaAgachado = false;
    private boolean seEstaMoviendo = false;
    private boolean mirandoDerecha = true;
    private int direccionX = 0;

    // =====================================================
    // ANIMACIÓN
    // =====================================================
    private int frameActual = 0;
    private float tiempoAnimacion = 0;
    private float tiempoEntreFrames = 0.15f;
    private int jumpFrameIndex = 0;

    // =====================================================
    // NIVEL ACTUAL
    // =====================================================
    private int nivelActual = 1;

    private Array<Rectangle> plataformas = new Array<>();
    private Array<Integer> plataformasTipo = new Array<>();
    private Array<Rectangle> engranajes = new Array<>();
    private Array<Enemigo> enemigos = new Array<>();
    private Array<Vapor> vapores = new Array<>();

    private Rectangle puerta = new Rectangle();
    private boolean puertaAbierta = false;

    private int engranajesTotales = 0;
    private int engranajesRecogidos = 0;

    // =====================================================
    // PUNTAJE, VIDAS Y TIEMPOS
    // =====================================================
    private int vidas = VIDAS_INICIALES;
    private int puntaje = 0;
    private int puntajeInicioNivel = 0;
    private int bonusTiempo = 0;
    private int mejorPuntaje = 0;

    private float tiempoNivel = 0;       // cronometro del nivel
    private float tiempoReloj = 0;       // reloj para animar cosas
    private float invulnerable = 0;      // segundos de proteccion tras un golpe

    private String mensaje = "";
    private float tiempoMensaje = 0;

    private Preferences preferencias;

    // =====================================================
    // CREATE
    // =====================================================
    @Override
    public void create() {

        batch = new SpriteBatch();

        camera = new OrthographicCamera();

        viewport = new FitViewport(ANCHO_MUNDO, ALTO_MUNDO, camera);
        viewport.apply();

        camera.position.set(ANCHO_MUNDO / 2f, ALTO_MUNDO / 2f, 0);
        camera.update();

        fondo = new Texture("background_1.jpg");

        // ---------------------------------------------
        // Animación caminar
        // ---------------------------------------------
        personajeWalk = new Texture[4];

        personajeWalk[0] = new Texture("characters/player/guardian/walk/walk_5.png");
        personajeWalk[1] = new Texture("characters/player/guardian/walk/walk_6.png");
        personajeWalk[2] = new Texture("characters/player/guardian/walk/walk_7.png");
        personajeWalk[3] = new Texture("characters/player/guardian/walk/walk_8.png");

        // ---------------------------------------------
        // Animación salto
        // ---------------------------------------------
        personajeJump = new Texture[3];

        personajeJump[0] = new Texture("characters/player/guardian/jump/jump_4.png");
        personajeJump[1] = new Texture("characters/player/guardian/jump/jump_5.png");
        personajeJump[2] = new Texture("characters/player/guardian/jump/jump_6.png");

        // ---------------------------------------------
        // Animación agacharse
        // ---------------------------------------------
        personajeCrouch = new Texture[2];

        personajeCrouch[0] = new Texture("characters/player/guardian/crouch/crouch_3.png");
        personajeCrouch[1] = new Texture("characters/player/guardian/crouch/crouch_4.png");

        // ---------------------------------------------
        // Texturas de bloques (sin el borde transparente)
        // ---------------------------------------------
        bloques = new TextureRegion[4];

        bloques[0] = cargarBloque("blocks/block_5.png");
        bloques[1] = cargarBloque("blocks/block_6.png");
        bloques[2] = cargarBloque("blocks/block_7.png");
        bloques[3] = cargarBloque("blocks/block_8.png");

        personajeActual = personajeWalk[0];

        // ---------------------------------------------
        // Botones táctiles
        // ---------------------------------------------
        btnIzquierdaActivo = new Texture("buttons/izquierda_activo_.png");
        btnIzquierdaInactivo = new Texture("buttons/izquierda_inactivo_.png");
        btnDerechaActivo = new Texture("buttons/derecha_activo_.png");
        btnDerechaInactivo = new Texture("buttons/derecha_inactivo_.png");
        btnArribaActivo = new Texture("buttons/arriba_activo_.png");
        btnArribaInactivo = new Texture("buttons/arriba_inactivo_.png");
        btnAbajoActivo = new Texture("buttons/abajo_activo_.png");
        btnAbajoInactivo = new Texture("buttons/abajo_inactivo_.png");

        rectBtnIzquierda = new Rectangle(80, 80, 160, 160);
        rectBtnDerecha = new Rectangle(280, 80, 160, 160);
        rectBtnAbajo = new Rectangle(1360, 80, 160, 160);
        rectBtnArriba = new Rectangle(1560, 240, 160, 160);

        // Boton de musica (arriba a la derecha)
        rectBtnMusica = new Rectangle(ANCHO_MUNDO - 340, ALTO_MUNDO - 100, 310, 70);

        // ---------------------------------------------
        // Texturas creadas por codigo
        // ---------------------------------------------
        texturaEngranaje = crearTexturaEngranaje();
        texturaEnemigo = crearTexturaEnemigo();
        texturaVapor = crearTexturaVapor();
        pixelBlanco = crearPixelBlanco();

        // ---------------------------------------------
        // Fuente del HUD
        // ---------------------------------------------
        fuente = new BitmapFont();
        fuente.getRegion().getTexture().setFilter(
            Texture.TextureFilter.Linear,
            Texture.TextureFilter.Linear
        );

        // ---------------------------------------------
        // Audio (archivos en assets/music y assets/sounds)
        // ---------------------------------------------
        musica = Gdx.audio.newMusic(Gdx.files.internal("music/musica_fondo.ogg"));
        musica.setLooping(true);
        musica.setVolume(0.45f);
        musica.play();

        sonidoSalto = Gdx.audio.newSound(Gdx.files.internal("sounds/salto.ogg"));
        sonidoEngranaje = Gdx.audio.newSound(Gdx.files.internal("sounds/engranaje.ogg"));
        sonidoGolpe = Gdx.audio.newSound(Gdx.files.internal("sounds/golpe.ogg"));
        sonidoVictoria = Gdx.audio.newSound(Gdx.files.internal("sounds/victoria.ogg"));
        sonidoDanio = Gdx.audio.newSound(Gdx.files.internal("sounds/danio.ogg"));
        sonidoPisoton = Gdx.audio.newSound(Gdx.files.internal("sounds/pisoton.ogg"));
        sonidoPuerta = Gdx.audio.newSound(Gdx.files.internal("sounds/puerta.ogg"));
        sonidoGameOver = Gdx.audio.newSound(Gdx.files.internal("sounds/gameover.ogg"));

        // ---------------------------------------------
        // Mejor puntaje guardado
        // ---------------------------------------------
        preferencias = Gdx.app.getPreferences("guardian_demo");
        mejorPuntaje = preferencias.getInteger("mejor", 0);

        // Se carga el nivel 1 de fondo y se muestra el menu
        cargarNivel(1);
        estado = ESTADO_MENU;
        tiempoEstado = 0;
    }

    // =====================================================
    // CARGAR BLOQUE
    // =====================================================

    // Busca el rectángulo que sí tiene dibujo (sin el borde transparente)
    private TextureRegion cargarBloque(String ruta) {

        Pixmap mapa = new Pixmap(Gdx.files.internal(ruta));

        int minX = mapa.getWidth();
        int minY = mapa.getHeight();
        int maxX = 0;
        int maxY = 0;

        for (int y = 0; y < mapa.getHeight(); y++) {
            for (int x = 0; x < mapa.getWidth(); x++) {

                int alfa = mapa.getPixel(x, y) & 0xff;

                if (alfa > 127) {
                    minX = Math.min(minX, x);
                    minY = Math.min(minY, y);
                    maxX = Math.max(maxX, x);
                    maxY = Math.max(maxY, y);
                }
            }
        }

        Texture textura = new Texture(mapa);
        mapa.dispose();

        return new TextureRegion(textura, minX, minY, maxX - minX + 1, maxY - minY + 1);
    }

    // =====================================================
    // TEXTURAS CREADAS POR CODIGO
    // =====================================================

    // Engranaje dorado 64x64
    private Texture crearTexturaEngranaje() {

        Pixmap mapa = new Pixmap(64, 64, Pixmap.Format.RGBA8888);

        mapa.setColor(0.45f, 0.30f, 0.05f, 1f);

        for (int i = 0; i < 8; i++) {
            double angulo = i * Math.PI / 4;
            int cx = (int) (32 + Math.cos(angulo) * 26);
            int cy = (int) (32 + Math.sin(angulo) * 26);
            mapa.fillCircle(cx, cy, 6);
        }

        mapa.fillCircle(32, 32, 26);

        mapa.setColor(1f, 0.80f, 0.15f, 1f);
        mapa.fillCircle(32, 32, 22);

        mapa.setColor(0.45f, 0.30f, 0.05f, 1f);
        mapa.fillCircle(32, 32, 9);

        return convertirATextura(mapa);
    }

    // Robot de chatarra 64x64 (rojo, con ruedas y cara enojada)
    private Texture crearTexturaEnemigo() {

        Pixmap mapa = new Pixmap(64, 64, Pixmap.Format.RGBA8888);

        // Antena
        mapa.setColor(0.3f, 0.3f, 0.3f, 1f);
        mapa.fillRectangle(30, 4, 4, 10);
        mapa.setColor(1f, 0.85f, 0.1f, 1f);
        mapa.fillCircle(32, 5, 4);

        // Ruedas
        mapa.setColor(0.12f, 0.12f, 0.12f, 1f);
        mapa.fillCircle(17, 55, 8);
        mapa.fillCircle(47, 55, 8);

        // Cuerpo
        mapa.setColor(0.45f, 0.10f, 0.08f, 1f);
        mapa.fillRectangle(6, 14, 52, 38);
        mapa.setColor(0.80f, 0.22f, 0.16f, 1f);
        mapa.fillRectangle(10, 18, 44, 30);

        // Ojos
        mapa.setColor(1f, 1f, 1f, 1f);
        mapa.fillCircle(22, 33, 8);
        mapa.fillCircle(42, 33, 8);
        mapa.setColor(0f, 0f, 0f, 1f);
        mapa.fillCircle(24, 34, 4);
        mapa.fillCircle(44, 34, 4);

        // Cejas enojadas
        mapa.setColor(0.1f, 0.03f, 0.03f, 1f);
        for (int d = 0; d < 3; d++) {
            mapa.drawLine(12, 20 + d, 30, 27 + d);
            mapa.drawLine(52, 20 + d, 34, 27 + d);
        }

        return convertirATextura(mapa);
    }

    // Bolita suave y blanca para dibujar el vapor
    private Texture crearTexturaVapor() {

        Pixmap mapa = new Pixmap(64, 64, Pixmap.Format.RGBA8888);

        // Circulos cada vez mas chicos: al sumarse, el centro queda mas opaco
        for (int radio = 30; radio >= 4; radio -= 2) {
            mapa.setColor(0.95f, 0.95f, 0.95f, 0.09f);
            mapa.fillCircle(32, 32, radio);
        }

        return convertirATextura(mapa);
    }

    private Texture crearPixelBlanco() {

        Pixmap mapa = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        mapa.setColor(1f, 1f, 1f, 1f);
        mapa.fill();

        Texture textura = new Texture(mapa);
        mapa.dispose();

        return textura;
    }

    private Texture convertirATextura(Pixmap mapa) {

        Texture textura = new Texture(mapa);
        mapa.dispose();
        textura.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);

        return textura;
    }

    // =====================================================
    // NIVELES
    // =====================================================

    private void agregarBloque(float x, int fila, int tipo) {

        plataformas.add(new Rectangle(x, SUELO_Y + fila * TAM_BLOQUE, TAM_BLOQUE, TAM_BLOQUE));
        plataformasTipo.add(tipo);
    }

    private void agregarEngranaje(float x, float y) {

        engranajes.add(new Rectangle(x, y, TAM_ENGRANAJE, TAM_ENGRANAJE));
    }

    // y = altura donde apoya el robot (SUELO_Y o la parte de arriba de un bloque)
    private void agregarEnemigo(float minX, float maxX, float y, float velocidad) {

        enemigos.add(new Enemigo(minX, maxX, y, velocidad));
    }

    private void agregarVapor(float x, float fase) {

        vapores.add(new Vapor(x, fase));
    }

    // Prepara todo lo necesario para jugar el nivel indicado
    private void cargarNivel(int numero) {

        nivelActual = numero;

        plataformas.clear();
        plataformasTipo.clear();
        engranajes.clear();
        enemigos.clear();
        vapores.clear();

        if (numero == 1) {
            construirNivel1();
        } else if (numero == 2) {
            construirNivel2();
        } else {
            construirNivel3();
        }

        engranajesTotales = engranajes.size;
        engranajesRecogidos = 0;

        puerta.set(1400, SUELO_Y, 110, 170);
        puertaAbierta = false;

        // Jugador al inicio
        posXPersonaje = INICIO_X;
        posYPersonaje = SUELO_Y;
        velocidadY = 0;
        enSuelo = true;
        enSueloAnterior = true;
        mirandoDerecha = true;
        estaAgachado = false;
        seEstaMoviendo = false;
        direccionX = 0;
        frameActual = 0;
        tiempoAnimacion = 0;
        personajeActual = personajeWalk[0];

        tiempoNivel = 0;
        invulnerable = 0;

        estado = ESTADO_JUGANDO;
        tiempoEstado = 0;

        if (numero == 1) {
            mostrarMensaje("NIVEL 1: recoge los engranajes y llega a la salida", 5f);
        } else if (numero == 2) {
            mostrarMensaje("NIVEL 2: cuidado con el vapor y los robots", 5f);
        } else {
            mostrarMensaje("NIVEL 3: sube la torre, no mires abajo", 5f);
        }
    }

    // ---------- NIVEL 1: la escalera ----------
    private void construirNivel1() {

        agregarBloque(650, 0, 0);
        agregarBloque(820, 1, 1);
        agregarBloque(990, 2, 2);
        agregarBloque(1160, 1, 3);

        agregarEngranaje(420, SUELO_Y + 25);
        agregarEngranaje(545, SUELO_Y + 25);
        agregarEngranaje(670, SUELO_Y + 1 * TAM_BLOQUE + 30);
        agregarEngranaje(840, SUELO_Y + 2 * TAM_BLOQUE + 30);
        agregarEngranaje(1010, SUELO_Y + 3 * TAM_BLOQUE + 30);
        agregarEngranaje(1100, SUELO_Y + 3 * TAM_BLOQUE + 50);
        agregarEngranaje(1180, SUELO_Y + 2 * TAM_BLOQUE + 30);
        agregarEngranaje(1320, SUELO_Y + 25);

        // Un robot patrulla el suelo antes de la escalera
        agregarEnemigo(280, 570, SUELO_Y, 90);
    }

    // ---------- NIVEL 2: vapor y robots ----------
    private void construirNivel2() {

        agregarBloque(350, 0, 0);
        agregarBloque(450, 0, 1);
        agregarBloque(640, 1, 2);
        agregarBloque(740, 1, 3);
        agregarBloque(930, 2, 0);
        agregarBloque(1120, 1, 1);
        agregarBloque(1260, 0, 2);

        agregarEngranaje(200, SUELO_Y + 25);
        agregarEngranaje(380, SUELO_Y + 1 * TAM_BLOQUE + 30);
        agregarEngranaje(480, SUELO_Y + 1 * TAM_BLOQUE + 30);
        agregarEngranaje(670, SUELO_Y + 2 * TAM_BLOQUE + 30);
        agregarEngranaje(770, SUELO_Y + 2 * TAM_BLOQUE + 30);
        agregarEngranaje(960, SUELO_Y + 3 * TAM_BLOQUE + 30);
        agregarEngranaje(1075, SUELO_Y + 25);
        agregarEngranaje(1150, SUELO_Y + 2 * TAM_BLOQUE + 30);
        agregarEngranaje(1290, SUELO_Y + 1 * TAM_BLOQUE + 30);

        // Robot bajo los bloques y otro sobre la plataforma alta
        agregarEnemigo(560, 880, SUELO_Y, 100);
        agregarEnemigo(650, 750, SUELO_Y + 2 * TAM_BLOQUE, 70);

        agregarVapor(260, 1.0f);
        agregarVapor(1000, 0f);
    }

    // ---------- NIVEL 3: la torre ----------
    private void construirNivel3() {

        agregarBloque(300, 0, 0);
        agregarBloque(400, 1, 1);
        agregarBloque(500, 2, 2);
        agregarBloque(600, 3, 3);
        agregarBloque(760, 3, 0);
        agregarBloque(950, 2, 1);
        agregarBloque(1100, 1, 2);
        agregarBloque(1250, 0, 3);

        agregarEngranaje(150, SUELO_Y + 25);
        agregarEngranaje(330, SUELO_Y + 1 * TAM_BLOQUE + 30);
        agregarEngranaje(430, SUELO_Y + 2 * TAM_BLOQUE + 30);
        agregarEngranaje(530, SUELO_Y + 3 * TAM_BLOQUE + 30);
        agregarEngranaje(630, SUELO_Y + 4 * TAM_BLOQUE + 30);
        agregarEngranaje(790, SUELO_Y + 4 * TAM_BLOQUE + 30);
        agregarEngranaje(880, SUELO_Y + 4 * TAM_BLOQUE + 50);
        agregarEngranaje(980, SUELO_Y + 3 * TAM_BLOQUE + 30);
        agregarEngranaje(1130, SUELO_Y + 2 * TAM_BLOQUE + 30);
        agregarEngranaje(1280, SUELO_Y + 1 * TAM_BLOQUE + 30);

        // Dos robots patrullan el suelo bajo la torre y un guardia vigila la cima
        agregarEnemigo(440, 800, SUELO_Y, 110);
        agregarEnemigo(820, 1160, SUELO_Y, 95);
        agregarEnemigo(760, 780, SUELO_Y + 4 * TAM_BLOQUE, 30);

        agregarVapor(220, 0.7f);
        agregarVapor(560, 0f);
        agregarVapor(1000, 1.5f);
    }

    // =====================================================
    // FLUJO DEL JUEGO (EMPEZAR, SIGUIENTE NIVEL, REINTENTAR)
    // =====================================================

    private void iniciarPartida() {

        puntaje = 0;
        puntajeInicioNivel = 0;
        vidas = VIDAS_INICIALES;
        cargarNivel(1);
    }

    private void siguienteNivel() {

        puntajeInicioNivel = puntaje;
        cargarNivel(nivelActual + 1);
    }

    // Reintenta el nivel actual: vuelve el puntaje y las vidas
    private void reiniciarNivel() {

        puntaje = puntajeInicioNivel;
        vidas = VIDAS_INICIALES;
        cargarNivel(nivelActual);
    }

    private void volverAlMenu() {

        cargarNivel(1);
        estado = ESTADO_MENU;
        tiempoEstado = 0;
        tiempoMensaje = 0;
    }

    private void mostrarMensaje(String texto, float segundos) {

        mensaje = texto;
        tiempoMensaje = segundos;
    }

    private void guardarMejorPuntaje() {

        if (puntaje > mejorPuntaje) {
            mejorPuntaje = puntaje;
            preferencias.putInteger("mejor", mejorPuntaje);
            preferencias.flush();
        }
    }

    private void perderVida() {

        // Mientras esta protegido no recibe daño
        if (invulnerable > 0) {
            return;
        }

        vidas--;
        sonidoDanio.play(0.8f);

        seEstaMoviendo = false;
        estaAgachado = false;

        if (vidas <= 0) {

            vidas = 0;
            estado = ESTADO_GAME_OVER;
            tiempoEstado = 0;
            sonidoGameOver.play(0.8f);
            guardarMejorPuntaje();
            return;
        }

        // Reaparece al inicio del nivel (conserva los engranajes recogidos)
        posXPersonaje = INICIO_X;
        posYPersonaje = SUELO_Y;
        velocidadY = 0;
        enSuelo = true;
        invulnerable = TIEMPO_INVULNERABLE;

        mostrarMensaje("Perdiste una vida!", 1.5f);
    }

    private void completarNivel() {

        // Bonus por rapidez: mientras menos tardes, mas puntos
        int tiempoMaximo = 45 + nivelActual * 15;
        bonusTiempo = Math.max(0, tiempoMaximo - (int) tiempoNivel) * 10;
        puntaje += bonusTiempo;

        seEstaMoviendo = false;
        estaAgachado = false;
        tiempoEstado = 0;
        sonidoVictoria.play(0.8f);

        if (nivelActual >= TOTAL_NIVELES) {
            estado = ESTADO_FIN;
        } else {
            estado = ESTADO_NIVEL_COMPLETO;
        }

        guardarMejorPuntaje();
    }

    // =====================================================
    // CICLO PRINCIPAL DEL JUEGO
    // =====================================================

    @Override
    public void render() {

        // Limitamos el tiempo por frame para que la fisica no falle
        float deltaTime = Math.min(Gdx.graphics.getDeltaTime(), 1 / 30f);

        tiempoReloj += deltaTime;

        // 0. Musica, reiniciar y botones de los menus
        procesarEntradaGeneral();

        if (estado == ESTADO_JUGANDO) {

            actualizarJuego(deltaTime);

        } else {
            tiempoEstado += deltaTime;
        }

        if (tiempoMensaje > 0) {
            tiempoMensaje -= deltaTime;
        }

        // Animaciones
        updateAnimation(deltaTime);

        // Dibujar pantalla
        dibujar();
    }

    // Todo lo que pasa mientras se juega
    private void actualizarJuego(float deltaTime) {

        handleInput(deltaTime);
        updatePhysics(deltaTime);

        tiempoNivel += deltaTime;

        if (invulnerable > 0) {
            invulnerable -= deltaTime;
        }

        updateEngranajes();

        updateEnemigos(deltaTime);
        if (estado != ESTADO_JUGANDO) {
            return;
        }

        updateVapores();
        if (estado != ESTADO_JUGANDO) {
            return;
        }

        updatePuerta();
    }

    @Override
    public void resize(int width, int height) {

        viewport.update(width, height);
    }

    @Override
    public void pause() {

        if (musica != null && musica.isPlaying()) {
            musica.pause();
        }
    }

    @Override
    public void resume() {

        if (musica != null && musicaActivada) {
            musica.play();
        }
    }

    // =====================================================
    // DIBUJAR
    // =====================================================

    private void dibujar() {

        ScreenUtils.clear(0.15f, 0.15f, 0.2f, 1f);

        camera.update();

        batch.setProjectionMatrix(camera.combined);

        batch.begin();

        // Fondo
        batch.draw(fondo, 0, 0, ANCHO_MUNDO, ALTO_MUNDO);

        // Plataformas
        for (int i = 0; i < plataformas.size; i++) {

            Rectangle plataforma = plataformas.get(i);
            int tipo = plataformasTipo.get(i);

            batch.draw(
                bloques[tipo],
                plataforma.x,
                plataforma.y,
                plataforma.width,
                plataforma.height
            );
        }

        dibujarPuerta();
        dibujarVapores();
        dibujarEngranajes();
        dibujarEnemigos();
        dibujarPersonaje();

        // Botones táctiles
        batch.draw(botonIzquierdaActivo ? btnIzquierdaActivo : btnIzquierdaInactivo, rectBtnIzquierda.x, rectBtnIzquierda.y, rectBtnIzquierda.width, rectBtnIzquierda.height);
        batch.draw(botonDerechaActivo ? btnDerechaActivo : btnDerechaInactivo, rectBtnDerecha.x, rectBtnDerecha.y, rectBtnDerecha.width, rectBtnDerecha.height);
        batch.draw(botonAbajoActivo ? btnAbajoActivo : btnAbajoInactivo, rectBtnAbajo.x, rectBtnAbajo.y, rectBtnAbajo.width, rectBtnAbajo.height);
        batch.draw(botonArribaActivo ? btnArribaActivo : btnArribaInactivo, rectBtnArriba.x, rectBtnArriba.y, rectBtnArriba.width, rectBtnArriba.height);

        dibujarHud();

        if (estado == ESTADO_JUGANDO) {
            dibujarMensaje();
        } else if (estado == ESTADO_MENU) {
            dibujarPantallaMenu();
        } else if (estado == ESTADO_NIVEL_COMPLETO) {
            dibujarPantallaNivelCompleto();
        } else if (estado == ESTADO_GAME_OVER) {
            dibujarPantallaGameOver();
        } else if (estado == ESTADO_FIN) {
            dibujarPantallaFin();
        }

        batch.end();
    }

    private void dibujarPersonaje() {

        float altoActual;

        if (estaAgachado) {
            altoActual = altoCrouch;
        } else {
            altoActual = altoNormal;
        }

        // Parpadea mientras esta protegido tras un golpe
        if (invulnerable > 0 && ((int) (tiempoReloj * 10)) % 2 == 0) {
            batch.setColor(1f, 1f, 1f, 0.35f);
        }

        batch.draw(
            personajeActual,
            posXPersonaje,
            posYPersonaje - AJUSTE_PIES,
            ancho,
            altoActual,
            0,
            0,
            personajeActual.getWidth(),
            personajeActual.getHeight(),
            !mirandoDerecha,
            false
        );

        batch.setColor(Color.WHITE);
    }

    // Engranajes: giran (se ensanchan y angostan) y flotan suavemente
    private void dibujarEngranajes() {

        for (int i = 0; i < engranajes.size; i++) {

            Rectangle e = engranajes.get(i);

            float giro = Math.abs(MathUtils.cos(tiempoReloj * 3f + i * 0.7f));
            float anchoDibujo = Math.max(10f, TAM_ENGRANAJE * giro);
            float flotar = MathUtils.sin(tiempoReloj * 4f + i) * 6f;

            batch.draw(
                texturaEngranaje,
                e.x + (TAM_ENGRANAJE - anchoDibujo) / 2f,
                e.y + flotar,
                anchoDibujo,
                TAM_ENGRANAJE
            );
        }
    }

    private void dibujarEnemigos() {

        for (int i = 0; i < enemigos.size; i++) {

            Enemigo e = enemigos.get(i);

            if (!e.vivo) {
                continue;
            }

            // Se voltea segun hacia donde camina
            batch.draw(
                texturaEnemigo,
                e.caja.x,
                e.caja.y,
                e.caja.width,
                e.caja.height,
                0,
                0,
                texturaEnemigo.getWidth(),
                texturaEnemigo.getHeight(),
                e.direccion < 0,
                false
            );
        }
    }

    private void dibujarVapores() {

        for (int i = 0; i < vapores.size; i++) {

            Vapor v = vapores.get(i);

            boolean activo = vaporActivo(v);
            boolean avisando = vaporAvisando(v);

            // Base metalica de la salida de vapor (roja cuando va a salir)
            if (avisando && ((int) (tiempoReloj * 10)) % 2 == 0) {
                batch.setColor(0.9f, 0.2f, 0.1f, 1f);
            } else {
                batch.setColor(0.22f, 0.22f, 0.25f, 1f);
            }
            batch.draw(pixelBlanco, v.zona.x - 6, SUELO_Y - 4, v.zona.width + 12, 16);
            batch.setColor(Color.WHITE);

            if (activo) {

                // Bolitas de vapor que suben y se hacen grandes
                for (int k = 0; k < 6; k++) {

                    float subida = (k * 24 + tiempoReloj * 150) % v.zona.height;
                    float tam = 36 + subida * 0.35f;
                    float alfa = 0.95f - subida / (v.zona.height + 30);
                    float vaiven = MathUtils.sin(tiempoReloj * 6f + k * 1.7f) * 7f;

                    batch.setColor(1f, 1f, 1f, alfa);
                    batch.draw(
                        texturaVapor,
                        v.zona.x + v.zona.width / 2f - tam / 2f + vaiven,
                        SUELO_Y + 8 + subida,
                        tam,
                        tam
                    );
                }

                batch.setColor(Color.WHITE);

            } else if (avisando) {

                // Un poquito de vapor antes de salir
                batch.setColor(1f, 1f, 1f, 0.5f);
                batch.draw(texturaVapor, v.zona.x + 5, SUELO_Y + 10, 40, 40);
                batch.setColor(Color.WHITE);
            }
        }
    }

    private void dibujarPuerta() {

        // Marco
        batch.setColor(0.18f, 0.18f, 0.20f, 1f);
        batch.draw(pixelBlanco, puerta.x - 10, puerta.y, puerta.width + 20, puerta.height + 12);

        // Interior: roja si esta cerrada, brillante si esta abierta
        if (puertaAbierta) {
            float brillo = 0.65f + 0.3f * MathUtils.sin(tiempoReloj * 5f);
            batch.setColor(0.3f, 0.9f, 1f, brillo);
        } else {
            batch.setColor(0.45f, 0.08f, 0.08f, 1f);
        }
        batch.draw(pixelBlanco, puerta.x, puerta.y, puerta.width, puerta.height);
        batch.setColor(Color.WHITE);

        fuente.getData().setScale(1.8f);
        dibujarTextoCentrado(
            puertaAbierta ? "SALIDA" : "CERRADA",
            puerta.x + puerta.width / 2f,
            puerta.y + puerta.height + 45,
            Color.WHITE
        );
    }

    // Paneles superiores: nivel, engranajes, vidas, puntos, tiempo y musica
    private void dibujarHud() {

        float y = ALTO_MUNDO - 100;

        fuente.getData().setScale(2.0f);

        dibujarPanelTexto("Nivel " + nivelActual, 30, y, 190);
        dibujarPanelTexto("Engranajes: " + engranajesRecogidos + "/" + engranajesTotales, 235, y, 340);
        dibujarPanelTexto("Vidas: " + vidas, 590, y, 190);
        dibujarPanelTexto("Puntos: " + puntaje, 795, y, 280);
        dibujarPanelTexto("Tiempo: " + (int) tiempoNivel + " s", 1090, y, 250);

        // Boton de musica
        dibujarPanel(rectBtnMusica.x, rectBtnMusica.y, rectBtnMusica.width, rectBtnMusica.height, 0.55f);
        dibujarTextoCentrado(
            musicaActivada ? "Musica: ON" : "Musica: OFF",
            rectBtnMusica.x + rectBtnMusica.width / 2f,
            rectBtnMusica.y + rectBtnMusica.height / 2f,
            musicaActivada ? Color.WHITE : Color.LIGHT_GRAY
        );
    }

    private void dibujarPanelTexto(String texto, float x, float y, float w) {

        dibujarPanel(x, y, w, 70, 0.55f);
        dibujarTextoCentrado(texto, x + w / 2f, y + 35, Color.WHITE);
    }

    // Mensajes cortos en pantalla (instrucciones, avisos)
    private void dibujarMensaje() {

        if (tiempoMensaje <= 0) {
            return;
        }

        float alfa = Math.min(1f, tiempoMensaje);

        fuente.getData().setScale(2.2f);
        medidor.setText(fuente, mensaje);

        float cy = ALTO_MUNDO - 190;

        dibujarPanel(ANCHO_MUNDO / 2f - medidor.width / 2f - 30, cy - 40, medidor.width + 60, 80, 0.6f * alfa);

        colorTexto.set(1f, 1f, 1f, alfa);
        dibujarTextoCentrado(mensaje, ANCHO_MUNDO / 2f, cy, colorTexto);
    }

    // ---------- Pantallas ----------

    private void dibujarPantallaMenu() {

        dibujarPanel(0, 0, ANCHO_MUNDO, ALTO_MUNDO, 0.75f);

        dibujarLinea("GUARDIAN DE LA FABRICA", 5.5f, ALTO_MUNDO - 230, Color.GOLD);

        dibujarLinea("La fabrica se apago y las maquinas dejaron de girar.", 2.4f, ALTO_MUNDO - 360, Color.WHITE);
        dibujarLinea("Eres el Guardian: recoge todos los engranajes de cada seccion,", 2.4f, ALTO_MUNDO - 420, Color.WHITE);
        dibujarLinea("esquiva el vapor, salta sobre los robots de chatarra", 2.4f, ALTO_MUNDO - 480, Color.WHITE);
        dibujarLinea("y cruza la puerta para volver a encender la fabrica.", 2.4f, ALTO_MUNDO - 540, Color.WHITE);

        dibujarLinea("Flechas / A D = mover     W / ESPACIO = saltar     S = agacharse     M = musica     R = reiniciar nivel", 1.8f, ALTO_MUNDO - 650, Color.LIGHT_GRAY);

        dibujarLinea("Mejor puntaje: " + mejorPuntaje, 2.4f, ALTO_MUNDO - 730, Color.GOLD);

        if (((int) (tiempoReloj * 2)) % 2 == 0) {
            dibujarLinea("Toca la pantalla o presiona ENTER para comenzar", 2.8f, ALTO_MUNDO - 840, Color.WHITE);
        }

        fuente.getData().setScale(2.0f);
    }

    private void dibujarPantallaNivelCompleto() {

        dibujarPanel(0, 0, ANCHO_MUNDO, ALTO_MUNDO, 0.7f);

        dibujarLinea("NIVEL " + nivelActual + " COMPLETADO!", 5f, ALTO_MUNDO / 2f + 190, Color.GOLD);
        dibujarLinea("Engranajes: " + engranajesRecogidos + "/" + engranajesTotales, 2.6f, ALTO_MUNDO / 2f + 70, Color.WHITE);
        dibujarLinea("Tiempo: " + (int) tiempoNivel + " s    Bonus: +" + bonusTiempo, 2.6f, ALTO_MUNDO / 2f, Color.WHITE);
        dibujarLinea("Puntaje: " + puntaje, 3f, ALTO_MUNDO / 2f - 80, Color.GOLD);

        if (tiempoEstado > 1f && ((int) (tiempoReloj * 2)) % 2 == 0) {
            dibujarLinea("Toca la pantalla o presiona ENTER para el siguiente nivel", 2.4f, ALTO_MUNDO / 2f - 200, Color.LIGHT_GRAY);
        }

        fuente.getData().setScale(2.0f);
    }

    private void dibujarPantallaGameOver() {

        dibujarPanel(0, 0, ANCHO_MUNDO, ALTO_MUNDO, 0.75f);

        dibujarLinea("GAME OVER", 6f, ALTO_MUNDO / 2f + 150, Color.RED);
        dibujarLinea("Puntaje: " + puntaje + "     Mejor: " + mejorPuntaje, 2.8f, ALTO_MUNDO / 2f, Color.WHITE);

        if (tiempoEstado > 1f && ((int) (tiempoReloj * 2)) % 2 == 0) {
            dibujarLinea("Toca la pantalla o presiona ENTER para reintentar el nivel", 2.4f, ALTO_MUNDO / 2f - 140, Color.LIGHT_GRAY);
        }

        fuente.getData().setScale(2.0f);
    }

    private void dibujarPantallaFin() {

        dibujarPanel(0, 0, ANCHO_MUNDO, ALTO_MUNDO, 0.75f);

        dibujarLinea("FABRICA REPARADA!", 5.5f, ALTO_MUNDO / 2f + 220, Color.GOLD);
        dibujarLinea("Las maquinas vuelven a girar gracias a ti, Guardian.", 2.6f, ALTO_MUNDO / 2f + 90, Color.WHITE);
        dibujarLinea("Puntaje final: " + puntaje, 3f, ALTO_MUNDO / 2f - 10, Color.WHITE);
        dibujarLinea("Mejor puntaje: " + mejorPuntaje, 2.6f, ALTO_MUNDO / 2f - 90, Color.GOLD);

        if (tiempoEstado > 1.5f && ((int) (tiempoReloj * 2)) % 2 == 0) {
            dibujarLinea("Toca la pantalla o presiona ENTER para volver al menu", 2.4f, ALTO_MUNDO / 2f - 210, Color.LIGHT_GRAY);
        }

        fuente.getData().setScale(2.0f);
    }

    // ---------- Ayudas de dibujo ----------

    // Rectangulo negro semitransparente
    private void dibujarPanel(float x, float y, float w, float h, float alfa) {

        batch.setColor(0f, 0f, 0f, alfa);
        batch.draw(pixelBlanco, x, y, w, h);
        batch.setColor(Color.WHITE);
    }

    // Texto centrado en (cx, cy) con el tamaño de fuente actual
    private void dibujarTextoCentrado(String texto, float cx, float cy, Color color) {

        fuente.setColor(color);
        medidor.setText(fuente, texto);
        fuente.draw(batch, medidor, cx - medidor.width / 2f, cy + medidor.height / 2f);
    }

    // Linea de texto centrada en toda la pantalla
    private void dibujarLinea(String texto, float escala, float cy, Color color) {

        fuente.getData().setScale(escala);
        dibujarTextoCentrado(texto, ANCHO_MUNDO / 2f, cy, color);
    }

    // =====================================================
    // ENTRADAS GENERALES (MUSICA, REINICIO, MENUS)
    // =====================================================

    private void procesarEntradaGeneral() {

        boolean confirmar = false;

        if (Gdx.input.isKeyJustPressed(Input.Keys.M)) {
            alternarMusica();
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
            confirmar = true;
        }

        if (estado == ESTADO_MENU && Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
            confirmar = true;
        }

        // R reinicia el nivel mientras se juega
        if (estado == ESTADO_JUGANDO && Gdx.input.isKeyJustPressed(Input.Keys.R)) {
            reiniciarNivel();
            return;
        }

        // Toques NUEVOS en pantalla (cuando el dedo recien toca)
        for (int i = 0; i < 10; i++) {

            boolean tocando = Gdx.input.isTouched(i);

            if (tocando && !tocadoAntes[i]) {

                tempCoords.set(Gdx.input.getX(i), Gdx.input.getY(i), 0);
                viewport.unproject(tempCoords);

                if (rectBtnMusica.contains(tempCoords.x, tempCoords.y)) {
                    alternarMusica();
                } else {
                    confirmar = true;
                }
            }

            tocadoAntes[i] = tocando;
        }

        if (confirmar) {
            accionConfirmar();
        }
    }

    // Que hace ENTER / tocar la pantalla segun el estado
    private void accionConfirmar() {

        if (estado == ESTADO_MENU) {

            iniciarPartida();

        } else if (estado == ESTADO_NIVEL_COMPLETO) {

            if (tiempoEstado > 1f) {
                siguienteNivel();
            }

        } else if (estado == ESTADO_GAME_OVER) {

            if (tiempoEstado > 1f) {
                reiniciarNivel();
            }

        } else if (estado == ESTADO_FIN) {

            if (tiempoEstado > 1.5f) {
                volverAlMenu();
            }
        }
    }

    private void alternarMusica() {

        musicaActivada = !musicaActivada;

        if (musicaActivada) {
            musica.play();
        } else {
            musica.pause();
        }
    }

    // =====================================================
    // ENTRADAS DE JUEGO (TECLADO Y PANTALLA TÁCTIL)
    // =====================================================

    private void handleInput(float deltaTime) {

        botonIzquierdaActivo = false;
        botonDerechaActivo = false;
        botonArribaActivo = false;
        botonAbajoActivo = false;

        // Multi-touch de hasta 10 dedos
        for (int i = 0; i < 10; i++) {
            if (Gdx.input.isTouched(i)) {

                tempCoords.set(Gdx.input.getX(i), Gdx.input.getY(i), 0);
                viewport.unproject(tempCoords);

                if (rectBtnIzquierda.contains(tempCoords.x, tempCoords.y)) {
                    botonIzquierdaActivo = true;
                }
                if (rectBtnDerecha.contains(tempCoords.x, tempCoords.y)) {
                    botonDerechaActivo = true;
                }
                if (rectBtnArriba.contains(tempCoords.x, tempCoords.y)) {
                    botonArribaActivo = true;
                }
                if (rectBtnAbajo.contains(tempCoords.x, tempCoords.y)) {
                    botonAbajoActivo = true;
                }
            }
        }

        boolean moverIzq = Gdx.input.isKeyPressed(Input.Keys.LEFT)
            || Gdx.input.isKeyPressed(Input.Keys.A)
            || botonIzquierdaActivo;

        boolean moverDer = Gdx.input.isKeyPressed(Input.Keys.RIGHT)
            || Gdx.input.isKeyPressed(Input.Keys.D)
            || botonDerechaActivo;

        boolean agacharsePresionado = Gdx.input.isKeyPressed(Input.Keys.DOWN)
            || Gdx.input.isKeyPressed(Input.Keys.S)
            || botonAbajoActivo;

        // Saltar: solo cuando RECIÉN se pulsa (evita saltos infinitos al mantener)
        boolean saltarJustPressed = Gdx.input.isKeyJustPressed(Input.Keys.UP)
            || Gdx.input.isKeyJustPressed(Input.Keys.W)
            || Gdx.input.isKeyJustPressed(Input.Keys.SPACE)
            || (botonArribaActivo && !arribaPresionadoAnterior);

        arribaPresionadoAnterior = botonArribaActivo;

        // Dirección horizontal (si pulsa ambas, se cancelan)
        direccionX = 0;

        if (moverIzq) {
            direccionX -= 1;
        }
        if (moverDer) {
            direccionX += 1;
        }

        seEstaMoviendo = direccionX != 0;

        if (direccionX < 0) {
            mirandoDerecha = false;
        } else if (direccionX > 0) {
            mirandoDerecha = true;
        }

        // Saltar (solo si esta apoyado en el suelo o en un bloque)
        if (saltarJustPressed && enSuelo) {
            enSuelo = false;
            velocidadY = VELOCIDAD_SALTO;
            sonidoSalto.play(0.6f);
        }

        // Agacharse (solo en el suelo)
        estaAgachado = enSuelo && agacharsePresionado;
    }

    // =====================================================
    // FÍSICA Y COLISIONES
    // =====================================================

    private void ponerHitbox(float x, float y) {

        hitbox.set(x + MARGEN_X, y, ancho - 2 * MARGEN_X, ALTO_HITBOX);
    }

    private void updatePhysics(float deltaTime) {

        // --------------------------------------------------
        // MOVIMIENTO HORIZONTAL
        // --------------------------------------------------
        float velocidad = velocidadMovimiento;

        if (estaAgachado) {
            velocidad = velocidad * FACTOR_AGACHADO;
        }

        float nuevoX = posXPersonaje + direccionX * velocidad * deltaTime;

        // No salir de la pantalla
        nuevoX = MathUtils.clamp(nuevoX, -MARGEN_X, ANCHO_MUNDO - ancho + MARGEN_X);

        ponerHitbox(nuevoX, posYPersonaje);

        // Chocar con los lados de los bloques
        for (int i = 0; i < plataformas.size; i++) {

            Rectangle plataforma = plataformas.get(i);

            float parteSuperior = plataforma.y + plataforma.height;

            // Si los pies estan sobre el bloque, no es un choque lateral
            if (posYPersonaje >= parteSuperior - 0.5f) {
                continue;
            }

            if (hitbox.overlaps(plataforma)) {

                if (direccionX > 0) {
                    nuevoX = plataforma.x - MARGEN_X - hitbox.width;
                } else if (direccionX < 0) {
                    nuevoX = plataforma.x + plataforma.width - MARGEN_X;
                }

                ponerHitbox(nuevoX, posYPersonaje);
            }
        }

        posXPersonaje = nuevoX;

        // --------------------------------------------------
        // MOVIMIENTO VERTICAL (gravedad, aterrizar, golpear techo)
        // --------------------------------------------------
        enSuelo = false;

        velocidadY += GRAVEDAD * deltaTime;

        float nuevoY = posYPersonaje + velocidadY * deltaTime;

        ponerHitbox(posXPersonaje, nuevoY);

        for (int i = 0; i < plataformas.size; i++) {

            Rectangle plataforma = plataformas.get(i);

            if (hitbox.overlaps(plataforma)) {

                if (velocidadY <= 0) {

                    // Cayendo: aterriza sobre el bloque
                    nuevoY = plataforma.y + plataforma.height;
                    velocidadY = 0;
                    enSuelo = true;

                } else {

                    // Subiendo: se golpea la cabeza con la parte de abajo del bloque
                    nuevoY = plataforma.y - ALTO_HITBOX;
                    velocidadY = 0;
                    sonidoGolpe.play(0.5f);
                }

                ponerHitbox(posXPersonaje, nuevoY);
            }
        }

        // Suelo principal
        if (nuevoY <= SUELO_Y) {

            nuevoY = SUELO_Y;
            velocidadY = 0;
            enSuelo = true;
        }

        posYPersonaje = nuevoY;
    }

    // =====================================================
    // ENGRANAJES, ENEMIGOS, VAPOR Y PUERTA
    // =====================================================

    private void updateEngranajes() {

        ponerHitbox(posXPersonaje, posYPersonaje);

        // Se recorre al reves para poder quitar elementos sin problemas
        for (int i = engranajes.size - 1; i >= 0; i--) {

            if (hitbox.overlaps(engranajes.get(i))) {

                engranajes.removeIndex(i);
                engranajesRecogidos++;
                puntaje += 10;
                sonidoEngranaje.play(0.7f);
            }
        }

        // Al juntar todos se abre la puerta
        if (engranajes.size == 0 && !puertaAbierta) {

            puertaAbierta = true;
            sonidoPuerta.play(0.8f);
            mostrarMensaje("La puerta esta abierta! Ve a la SALIDA", 4f);
        }
    }

    private void updateEnemigos(float deltaTime) {

        ponerHitbox(posXPersonaje, posYPersonaje);

        for (int i = 0; i < enemigos.size; i++) {

            Enemigo e = enemigos.get(i);

            if (!e.vivo) {
                continue;
            }

            // Patrulla de un lado a otro
            e.caja.x += e.direccion * e.velocidad * deltaTime;

            if (e.caja.x <= e.minX) {
                e.caja.x = e.minX;
                e.direccion = 1;
            } else if (e.caja.x >= e.maxX) {
                e.caja.x = e.maxX;
                e.direccion = -1;
            }

            if (hitbox.overlaps(e.caja)) {

                // Si cae desde arriba, lo aplasta
                boolean desdeArriba = velocidadY <= 0
                    && posYPersonaje >= e.caja.y + e.caja.height * 0.55f;

                if (desdeArriba) {

                    e.vivo = false;
                    velocidadY = VELOCIDAD_REBOTE;
                    enSuelo = false;
                    puntaje += 100;
                    sonidoPisoton.play(0.7f);

                } else {

                    perderVida();

                    if (estado != ESTADO_JUGANDO) {
                        return;
                    }

                    ponerHitbox(posXPersonaje, posYPersonaje);
                }
            }
        }
    }

    private float fasePulso(Vapor v) {

        return (tiempoReloj + v.fase) % (T_VAPOR_ON + T_VAPOR_OFF);
    }

    private boolean vaporActivo(Vapor v) {

        return fasePulso(v) < T_VAPOR_ON;
    }

    // Los ultimos 0.6 s antes de salir da un aviso
    private boolean vaporAvisando(Vapor v) {

        return fasePulso(v) >= T_VAPOR_ON + T_VAPOR_OFF - 0.6f;
    }

    private void updateVapores() {

        ponerHitbox(posXPersonaje, posYPersonaje);

        for (int i = 0; i < vapores.size; i++) {

            Vapor v = vapores.get(i);

            if (vaporActivo(v) && hitbox.overlaps(v.zona)) {

                perderVida();
                return;
            }
        }
    }

    private void updatePuerta() {

        ponerHitbox(posXPersonaje, posYPersonaje);

        if (hitbox.overlaps(puerta)) {

            if (puertaAbierta) {
                completarNivel();
            } else {
                int faltan = engranajes.size;
                mostrarMensaje("Faltan " + faltan + " engranajes para abrir la puerta", 1.5f);
            }
        }
    }

    // =====================================================
    // ANIMACIONES
    // =====================================================

    private void updateAnimation(float deltaTime) {

        if (!enSuelo) {

            // Acaba de despegar (salto o caida desde un bloque)
            if (enSueloAnterior) {
                jumpFrameIndex = 0;
                tiempoAnimacion = 0;
                personajeActual = personajeJump[0];
            }

            tiempoAnimacion += deltaTime;

            if (tiempoAnimacion >= tiempoEntreFrames) {

                tiempoAnimacion = 0;

                if (jumpFrameIndex < personajeJump.length - 1) {
                    jumpFrameIndex++;
                }

                personajeActual = personajeJump[jumpFrameIndex];
            }

        } else if (estaAgachado) {

            personajeActual = personajeCrouch[1];
            tiempoAnimacion = 0;

        } else if (seEstaMoviendo) {

            tiempoAnimacion += deltaTime;

            if (tiempoAnimacion >= tiempoEntreFrames) {

                tiempoAnimacion = 0;

                frameActual = (frameActual + 1) % personajeWalk.length;

                personajeActual = personajeWalk[frameActual];
            }

        } else {

            // Reposo (quieto)
            frameActual = 0;
            tiempoAnimacion = 0;
            personajeActual = personajeWalk[0];
        }

        enSueloAnterior = enSuelo;
    }

    // =====================================================
    // LIBERAR MEMORIA
    // =====================================================

    @Override
    public void dispose() {

        batch.dispose();
        fondo.dispose();
        fuente.dispose();
        texturaEngranaje.dispose();
        texturaEnemigo.dispose();
        texturaVapor.dispose();
        pixelBlanco.dispose();

        for (Texture texture : personajeWalk) {
            texture.dispose();
        }

        for (Texture texture : personajeJump) {
            texture.dispose();
        }

        for (Texture texture : personajeCrouch) {
            texture.dispose();
        }

        for (TextureRegion bloque : bloques) {
            bloque.getTexture().dispose();
        }

        btnIzquierdaActivo.dispose();
        btnIzquierdaInactivo.dispose();
        btnDerechaActivo.dispose();
        btnDerechaInactivo.dispose();
        btnArribaActivo.dispose();
        btnArribaInactivo.dispose();
        btnAbajoActivo.dispose();
        btnAbajoInactivo.dispose();

        musica.dispose();
        sonidoSalto.dispose();
        sonidoEngranaje.dispose();
        sonidoGolpe.dispose();
        sonidoVictoria.dispose();
        sonidoDanio.dispose();
        sonidoPisoton.dispose();
        sonidoPuerta.dispose();
        sonidoGameOver.dispose();
    }
}
