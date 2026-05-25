package com.mygdx.game;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;

public class MyGdxGame extends ApplicationAdapter {
	private SpriteBatch batch;
	private OrthographicCamera camera;
	private BitmapFont font;

	// Игровые состояния
	private enum GameState { MENU, PLAYING, GAME_OVER }
	private GameState currentState;

	// Текстуры
	private Texture background;
	private Texture restartBackground;
	private Texture buttonTexture;
	private Texture tubeTop, tubeBottom;

	// Птичка
	private Animation<TextureRegion> birdAnimation;
	private float birdY;
	private float birdVelocity;
	private float birdWidth, birdHeight;
	private float animationTime;
	private Rectangle birdBounds;

	// Препятствия (трубы)
	private Array<Tube> tubes;
	private float tubeWidth, tubeHeight;
	private float tubeGap;
	private float tubeSpawnTimer;
	private float tubeSpeed;

	// Счет и рекорд
	private int score;
	private int highScore;
	private Preferences prefs;

	// Размеры экрана
	private float worldWidth, worldHeight;

	// Кнопки
	private Rectangle startButton;
	private Rectangle restartButton;

	@Override
	public void create() {
		batch = new SpriteBatch();
		camera = new OrthographicCamera();
		font = new BitmapFont();
		font.getData().setScale(3);

		// Загрузка рекорда
		prefs = Gdx.app.getPreferences("FlappyBird");
		highScore = prefs.getInteger("highScore", 0);

		// Настройка камеры
		worldWidth = 480;
		worldHeight = 800;
		camera.setToOrtho(false, worldWidth, worldHeight);

		// Загрузка текстур
		loadTextures();

		// Инициализация птицы
		initBird();

		// Инициализация труб
		tubes = new Array<>();
		tubeWidth = 80;
		tubeHeight = 500;
		tubeGap = 200;
		tubeSpeed = 200;
		tubeSpawnTimer = 0;

		// Инициализация счета
		score = 0;

		// Начальное состояние
		currentState = GameState.MENU;
		birdY = worldHeight / 2;
		birdVelocity = 0;

		// Создание границ птицы
		birdBounds = new Rectangle();

		// Кнопки (позиции)
		startButton = new Rectangle(worldWidth/2 - 100, worldHeight/2 - 50, 200, 100);
		restartButton = new Rectangle(worldWidth/2 - 100, worldHeight/2 - 150, 200, 100);
	}

	private void loadTextures() {
		background = new Texture("background/game_bg.png");
		restartBackground = new Texture("background/restart_bg.png");
		buttonTexture = new Texture("button/button_bg.png");
		tubeTop = new Texture("tube/tube.png");
		tubeBottom = new Texture("tube/tube_flipped.png");
	}

	private void initBird() {
		TextureRegion bird0 = new TextureRegion(new Texture("bird/bird0.png"));
		TextureRegion bird1 = new TextureRegion(new Texture("bird/bird1.png"));
		TextureRegion bird2 = new TextureRegion(new Texture("bird/bird2.png"));

		Array<TextureRegion> frames = new Array<>();
		frames.add(bird0);
		frames.add(bird1);
		frames.add(bird2);

		birdAnimation = new Animation<>(0.1f, frames);
		birdWidth = 50;
		birdHeight = 35;
		animationTime = 0f;
	}

	@Override
	public void render() {
		Gdx.gl.glClearColor(0, 0, 0, 1);
		Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

		camera.update();
		batch.setProjectionMatrix(camera.combined);

		update(Gdx.graphics.getDeltaTime());

		batch.begin();

		switch (currentState) {
			case MENU:
				drawMenu();
				break;
			case PLAYING:
				drawGame();
				break;
			case GAME_OVER:
				drawGameOver();
				break;
		}

		batch.end();

		handleInput();
	}

	private void update(float deltaTime) {
		if (currentState == GameState.PLAYING) {
			birdVelocity -= 900 * deltaTime;
			birdY += birdVelocity * deltaTime;

			animationTime += deltaTime;
			birdBounds.set(100, birdY, birdWidth, birdHeight);

			tubeSpawnTimer += deltaTime;
			if (tubeSpawnTimer > 1.5f) {
				spawnTube();
				tubeSpawnTimer = 0;
			}

			updateTubes(deltaTime);
			checkCollisions();

			if (birdY < 0 || birdY > worldHeight - birdHeight) {
				gameOver();
			}
		}
	}

	private void spawnTube() {
		float minHeight = 100;
		float maxHeight = worldHeight - tubeGap - minHeight;
		float randomHeight = minHeight + (float)Math.random() * (maxHeight - minHeight);

		tubes.add(new Tube(worldWidth, randomHeight));
	}

	private void updateTubes(float deltaTime) {
		for (int i = tubes.size - 1; i >= 0; i--) {
			Tube tube = tubes.get(i);
			tube.x -= tubeSpeed * deltaTime;

			if (tube.x + tubeWidth < 0) {
				tubes.removeIndex(i);
				score++;
				if (score > highScore) {
					highScore = score;
				}
			}
		}
	}

	private void checkCollisions() {
		for (Tube tube : tubes) {
			Rectangle topTube = new Rectangle(tube.x, tube.topY, tubeWidth, tubeHeight);
			Rectangle bottomTube = new Rectangle(tube.x, 0, tubeWidth, tube.topY - tubeGap);

			if (birdBounds.overlaps(topTube) || birdBounds.overlaps(bottomTube)) {
				gameOver();
				return;
			}
		}
	}

	private void handleInput() {
		if (Gdx.input.justTouched()) {
			int touchX = Gdx.input.getX();
			int touchY = Gdx.input.getY();
			touchY = (int)(worldHeight - touchY);

			Rectangle touchRect = new Rectangle(touchX, touchY, 1, 1);

			switch (currentState) {
				case MENU:
					if (startButton.contains(touchRect)) {
						startGame();
					}
					break;

				case PLAYING:
					birdVelocity = 350;
					break;

				case GAME_OVER:
					if (restartButton.contains(touchRect)) {
						resetGame();
					}
					break;
			}
		}
	}

	private void drawMenu() {
		batch.draw(background, 0, 0, worldWidth, worldHeight);

		// Кнопка Start
		batch.draw(buttonTexture, startButton.x, startButton.y, startButton.width, startButton.height);
		font.draw(batch, "START", worldWidth/2 - 70, worldHeight/2 + 10);

		// Рекорд
		font.getData().setScale(2);
		font.draw(batch, "Рекорд: " + highScore, worldWidth/2 - 100, worldHeight/2 - 100);
		font.getData().setScale(3);
	}

	private void drawGame() {
		batch.draw(background, 0, 0, worldWidth, worldHeight);

		for (Tube tube : tubes) {
			batch.draw(tubeTop, tube.x, tube.topY, tubeWidth, tubeHeight);
			batch.draw(tubeBottom, tube.x, 0, tubeWidth, tube.topY - tubeGap);
		}

		TextureRegion currentFrame = birdAnimation.getKeyFrame(animationTime, true);
		batch.draw(currentFrame, 100, birdY, birdWidth, birdHeight);

		// Счет
		font.getData().setScale(3);
		font.draw(batch, String.valueOf(score), worldWidth/2 - 20, worldHeight - 50);
	}

	private void drawGameOver() {
		batch.draw(restartBackground, 0, 0, worldWidth, worldHeight);

		// Текст Game Over
		font.getData().setScale(4);
		font.draw(batch, "GAME OVER", worldWidth/2 - 150, worldHeight/2 + 100);

		// Счет
		font.getData().setScale(2);
		font.draw(batch, "Счет: " + score, worldWidth/2 - 60, worldHeight/2);
		font.draw(batch, "Рекорд: " + highScore, worldWidth/2 - 90, worldHeight/2 - 50);

		// Кнопка рестарта
		font.getData().setScale(2.5f);
		batch.draw(buttonTexture, restartButton.x, restartButton.y, restartButton.width, restartButton.height);
		font.draw(batch, "RESTART", worldWidth/2 - 95, restartButton.y + 65);
	}

	private void startGame() {
		currentState = GameState.PLAYING;
		score = 0;
		birdY = worldHeight / 2;
		birdVelocity = 300;
		tubes.clear();
		tubeSpawnTimer = 0;
	}

	private void gameOver() {
		currentState = GameState.GAME_OVER;
		// Сохраняем рекорд
		if (score > highScore) {
			prefs.putInteger("highScore", highScore);
			prefs.flush();
		}
	}

	private void resetGame() {
		startGame();
	}

	@Override
	public void dispose() {
		batch.dispose();
		background.dispose();
		restartBackground.dispose();
		buttonTexture.dispose();
		tubeTop.dispose();
		tubeBottom.dispose();
		font.dispose();
	}

	private class Tube {
		float x;
		float topY;

		Tube(float x, float topY) {
			this.x = x;
			this.topY = topY;
		}
	}
}