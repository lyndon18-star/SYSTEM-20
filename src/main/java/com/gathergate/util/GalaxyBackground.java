package com.gathergate.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import javafx.animation.Animation;
import javafx.animation.AnimationTimer;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.util.Duration;

/**
 * Lightweight animated galaxy background (stars + drifting nebula glows).
 * Installed as unmanaged, mouse-transparent nodes so it won't affect layout.
 */
public final class GalaxyBackground {
    private static final String INSTALLED_KEY = "gathergate.galaxyBackground.installed";

    private GalaxyBackground() {}

    public static void installIfNeeded(Pane host) {
        if (host == null) {
            return;
        }
        if (Boolean.TRUE.equals(host.getProperties().get(INSTALLED_KEY))) {
            return;
        }
        host.getProperties().put(INSTALLED_KEY, Boolean.TRUE);

        Canvas starCanvas = new Canvas();
        starCanvas.setManaged(false);
        starCanvas.setMouseTransparent(true);
        starCanvas.setLayoutX(0.0);
        starCanvas.setLayoutY(0.0);
        starCanvas.widthProperty().bind(host.widthProperty());
        starCanvas.heightProperty().bind(host.heightProperty());

        Region blob1 = createBlob("rgba(99, 102, 241, 0.10)");
        Region blob2 = createBlob("rgba(236, 72, 153, 0.08)");
        Region blob3 = createBlob("rgba(168, 85, 247, 0.08)");

        host.getChildren().add(0, starCanvas);
        host.getChildren().add(1, blob1);
        host.getChildren().add(2, blob2);
        host.getChildren().add(3, blob3);

        LiveStarfield starfield = new LiveStarfield(starCanvas);
        starfield.start();

        List<Animation> animations = new ArrayList<>();
        animations.addAll(animateBlob(host, blob1, 0.10, 0.08, 540, 540, 26, 18, 0.0));
        animations.addAll(animateBlob(host, blob2, 0.70, 0.12, 760, 760, -22, 24, 0.7));
        animations.addAll(animateBlob(host, blob3, 0.40, 0.66, 600, 600, 18, -20, 1.2));

        host.widthProperty().addListener((obs, oldV, newV) -> positionBlobs(host, blob1, blob2, blob3));
        host.heightProperty().addListener((obs, oldV, newV) -> positionBlobs(host, blob1, blob2, blob3));
        positionBlobs(host, blob1, blob2, blob3);

        host.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null) {
                starfield.stop();
                for (Animation a : animations) {
                    try {
                        a.stop();
                    } catch (Exception ignored) {
                        // Best-effort cleanup
                    }
                }
            }
        });
    }

    private static Region createBlob(String backgroundColor) {
        Region blob = new Region();
        blob.setManaged(false);
        blob.setMouseTransparent(true);
        blob.setStyle(
                "-fx-background-color: " + backgroundColor + ";"
                        + "-fx-background-radius: 999;"
                        + "-fx-effect: dropshadow(gaussian, rgba(99, 102, 241, 0.14), 120, 0.35, 0, 0);");
        blob.setOpacity(0.85);
        return blob;
    }

    private static void positionBlobs(Pane host, Region blob1, Region blob2, Region blob3) {
        double w = host.getWidth();
        double h = host.getHeight();
        if (w <= 0.0 || h <= 0.0) {
            return;
        }

        layoutBlob(blob1, w * 0.10, h * 0.06, 540, 540);
        layoutBlob(blob2, w * 0.62, h * 0.08, 760, 760);
        layoutBlob(blob3, w * 0.34, h * 0.56, 600, 600);
    }

    private static void layoutBlob(Region blob, double x, double y, double bw, double bh) {
        if (blob == null) {
            return;
        }
        blob.setLayoutX(x);
        blob.setLayoutY(y);
        blob.setPrefSize(bw, bh);
    }

    private static List<Animation> animateBlob(
            Pane host,
            Region blob,
            double xFactor,
            double yFactor,
            double w,
            double h,
            double dx,
            double dy,
            double delaySeconds) {
        if (blob == null) {
            return List.of();
        }

        blob.setLayoutX(host.getWidth() * xFactor);
        blob.setLayoutY(host.getHeight() * yFactor);
        blob.setPrefSize(w, h);

        TranslateTransition drift = new TranslateTransition(Duration.seconds(30), blob);
        drift.setFromX(0.0);
        drift.setFromY(0.0);
        drift.setToX(dx);
        drift.setToY(dy);
        drift.setAutoReverse(true);
        drift.setCycleCount(TranslateTransition.INDEFINITE);
        drift.setInterpolator(Interpolator.EASE_BOTH);
        drift.setDelay(Duration.seconds(delaySeconds));
        drift.play();

        FadeTransition fade = new FadeTransition(Duration.seconds(22), blob);
        fade.setFromValue(0.70);
        fade.setToValue(0.92);
        fade.setAutoReverse(true);
        fade.setCycleCount(FadeTransition.INDEFINITE);
        fade.setInterpolator(Interpolator.EASE_BOTH);
        fade.setDelay(Duration.seconds(delaySeconds));
        fade.play();

        ScaleTransition scale = new ScaleTransition(Duration.seconds(28), blob);
        scale.setFromX(1.0);
        scale.setFromY(1.0);
        scale.setToX(1.08);
        scale.setToY(1.08);
        scale.setAutoReverse(true);
        scale.setCycleCount(ScaleTransition.INDEFINITE);
        scale.setInterpolator(Interpolator.EASE_BOTH);
        scale.setDelay(Duration.seconds(delaySeconds));
        scale.play();

        return List.of(drift, fade, scale);
    }

    private static final class LiveStarfield {
        private final Canvas canvas;
        private final Random random = new Random();
        private final List<Star> stars = new ArrayList<>();

        private AnimationTimer timer;
        private long lastNs = 0L;

        LiveStarfield(Canvas canvas) {
            this.canvas = canvas;
        }

        void start() {
            if (canvas == null) {
                return;
            }

            canvas.widthProperty().addListener((obs, oldV, newV) -> rebuildStars());
            canvas.heightProperty().addListener((obs, oldV, newV) -> rebuildStars());
            rebuildStars();

            timer = new AnimationTimer() {
                @Override
                public void handle(long now) {
                    if (lastNs == 0L) {
                        lastNs = now;
                        return;
                    }

                    double dt = (now - lastNs) / 1_000_000_000.0;
                    lastNs = now;

                    // Clamp to avoid huge jumps after window pause/minimize
                    dt = Math.min(dt, 0.050);

                    update(dt);
                    render();
                }
            };
            timer.start();
        }

        void stop() {
            if (timer != null) {
                timer.stop();
                timer = null;
            }
            lastNs = 0L;
        }

        private void rebuildStars() {
            if (canvas == null) {
                return;
            }

            double w = canvas.getWidth();
            double h = canvas.getHeight();
            if (w <= 0.0 || h <= 0.0) {
                return;
            }

            int target = (int) Math.round(220.0 * ((w * h) / (1200.0 * 700.0)));
            target = Math.max(160, Math.min(520, target));

            stars.clear();
            for (int i = 0; i < target; i++) {
                stars.add(Star.random(random, w, h));
            }
        }

        private void update(double dt) {
            if (canvas == null) {
                return;
            }

            double w = canvas.getWidth();
            double h = canvas.getHeight();

            double pad = 18.0;
            for (Star s : stars) {
                s.x += s.vx * dt;
                s.y += s.vy * dt;
                s.phase += s.twinkleSpeed * dt;

                if (s.x < -pad) s.x = w + pad;
                if (s.x > w + pad) s.x = -pad;
                if (s.y < -pad) s.y = h + pad;
                if (s.y > h + pad) s.y = -pad;
            }
        }

        private void render() {
            if (canvas == null) {
                return;
            }

            double w = canvas.getWidth();
            double h = canvas.getHeight();
            if (w <= 0.0 || h <= 0.0) {
                return;
            }

            GraphicsContext gc = canvas.getGraphicsContext2D();
            gc.clearRect(0, 0, w, h);

            for (Star s : stars) {
                double twinkle = 0.60 + (0.40 * Math.sin(s.phase));
                double alpha = clamp01(s.baseAlpha * twinkle);

                if (s.r > 1.8) {
                    gc.setGlobalAlpha(alpha * 0.18);
                    gc.setFill(s.color);
                    double gr = s.r * 6.5;
                    gc.fillOval(s.x - gr, s.y - gr, gr * 2.0, gr * 2.0);
                }

                gc.setGlobalAlpha(alpha);
                gc.setFill(s.color);
                gc.fillOval(s.x - s.r, s.y - s.r, s.r * 2.0, s.r * 2.0);
            }

            gc.setGlobalAlpha(1.0);
        }

        private static double clamp01(double v) {
            if (v < 0.0) return 0.0;
            if (v > 1.0) return 1.0;
            return v;
        }

        private static final class Star {
            double x;
            double y;
            double r;
            double vx;
            double vy;
            double baseAlpha;
            double twinkleSpeed;
            double phase;
            Color color;

            static Star random(Random random, double w, double h) {
                Star s = new Star();
                s.x = random.nextDouble() * w;
                s.y = random.nextDouble() * h;

                double depth = 0.35 + (random.nextDouble() * 0.95); // parallax factor
                s.r = 0.55 + (random.nextDouble() * 1.55 * depth);

                double speed = (6.0 + (random.nextDouble() * 26.0)) * depth; // px/s
                double angle = Math.toRadians(205.0 + (random.nextDouble() * 30.0)); // gentle down-left
                s.vx = Math.cos(angle) * speed;
                s.vy = Math.sin(angle) * speed;

                s.baseAlpha = 0.08 + (random.nextDouble() * 0.40);
                s.twinkleSpeed = 0.6 + (random.nextDouble() * 2.1);
                s.phase = random.nextDouble() * Math.PI * 2.0;

                double tint = random.nextDouble();
                if (tint < 0.14) {
                    s.color = Color.rgb(255, 244, 214);
                } else if (tint < 0.28) {
                    s.color = Color.rgb(214, 239, 255);
                } else {
                    s.color = Color.rgb(248, 250, 252);
                }

                return s;
            }
        }
    }
}

