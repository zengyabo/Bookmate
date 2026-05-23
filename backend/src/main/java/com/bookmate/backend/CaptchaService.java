package com.bookmate.backend;

import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class CaptchaService {

    private static final long EXPIRE_SECONDS = 300;
    private static final int BG_WIDTH = 320;
    private static final int BG_HEIGHT = 180;
    private static final int SLIDER_SIZE = 52;
    private static final int PADDING = 18;

    private record CaptchaRecord(int targetX, int targetY, String captchaToken, Instant expiresAt) {}

    private final Map<String, CaptchaRecord> store = new ConcurrentHashMap<>();
    private final Random random = new Random();

    public CaptchaChallengeDto generateCaptcha() {
        cleanupExpired();
        String captchaId = UUID.randomUUID().toString();
        int targetX = random.nextInt(BG_WIDTH - SLIDER_SIZE - (PADDING * 2)) + PADDING;
        int targetY = random.nextInt(BG_HEIGHT - SLIDER_SIZE - (PADDING * 2)) + PADDING;
        Instant expiresAt = Instant.now().plusSeconds(EXPIRE_SECONDS);
        String captchaToken = UUID.randomUUID().toString();
        store.put(captchaId, new CaptchaRecord(targetX, targetY, captchaToken, expiresAt));

        CaptchaImages images = renderImages(targetX, targetY);
        return new CaptchaChallengeDto(
                captchaId,
                captchaToken,
                images.backgroundBase64(),
                images.sliderBase64(),
                targetX,
                targetY,
                SLIDER_SIZE,
                BG_WIDTH,
                BG_HEIGHT,
                EXPIRE_SECONDS
        );
    }

    public boolean verifyAndConsume(String captchaId, String captchaToken, String captchaCode) {
        if (captchaId == null || captchaId.isBlank() || captchaToken == null || captchaToken.isBlank() || captchaCode == null || captchaCode.isBlank()) {
            return false;
        }
        CaptchaRecord rec = store.get(captchaId);
        if (rec == null) return false;
        if (Instant.now().isAfter(rec.expiresAt())) {
            store.remove(captchaId);
            return false;
        }
        if (!rec.captchaToken().equals(captchaToken.trim())) {
            return false;
        }
        int offset;
        try {
            offset = Integer.parseInt(captchaCode.trim());
        } catch (NumberFormatException e) {
            return false;
        }
        boolean ok = Math.abs(offset - rec.targetX()) <= 6;
        if (ok) {
            store.remove(captchaId);
        }
        return ok;
    }

    private void cleanupExpired() {
        Instant now = Instant.now();
        store.entrySet().removeIf(e -> now.isAfter(e.getValue().expiresAt()));
    }

    private CaptchaImages renderImages(int holeX, int holeY) {
        try {
            BufferedImage bg = new BufferedImage(BG_WIDTH, BG_HEIGHT, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = bg.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setPaint(new GradientPaint(0, 0, new Color(247, 249, 252), BG_WIDTH, BG_HEIGHT, new Color(230, 236, 245)));
            g.fillRect(0, 0, BG_WIDTH, BG_HEIGHT);

            for (int i = 0; i < 10; i++) {
                g.setColor(new Color(180 + random.nextInt(40), 180 + random.nextInt(40), 180 + random.nextInt(40), 120));
                int x = random.nextInt(BG_WIDTH);
                int y = random.nextInt(BG_HEIGHT);
                int r = 6 + random.nextInt(18);
                g.fill(new Ellipse2D.Double(x, y, r, r));
            }

            g.setColor(new Color(90, 97, 117, 180));
            for (int i = 0; i < 12; i++) {
                int x1 = random.nextInt(BG_WIDTH);
                int y1 = random.nextInt(BG_HEIGHT);
                int x2 = random.nextInt(BG_WIDTH);
                int y2 = random.nextInt(BG_HEIGHT);
                g.drawLine(x1, y1, x2, y2);
            }

            Shape hole = new RoundRectangle2D.Double(holeX, holeY, SLIDER_SIZE, SLIDER_SIZE, 14, 14);
            g.setComposite(AlphaComposite.Clear);
            g.fill(hole);
            g.setComposite(AlphaComposite.SrcOver);
            g.setStroke(new BasicStroke(3f));
            g.setColor(new Color(114, 130, 160));
            g.draw(hole);
            g.dispose();

            BufferedImage slider = new BufferedImage(SLIDER_SIZE, SLIDER_SIZE, BufferedImage.TYPE_INT_ARGB);
            Graphics2D sg = slider.createGraphics();
            sg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            sg.setColor(new Color(255, 255, 255, 0));
            sg.fillRect(0, 0, SLIDER_SIZE, SLIDER_SIZE);
            sg.setColor(new Color(114, 130, 160));
            sg.fill(new RoundRectangle2D.Double(0, 0, SLIDER_SIZE, SLIDER_SIZE, 14, 14));
            sg.setColor(new Color(255, 255, 255, 220));
            sg.fill(new RoundRectangle2D.Double(6, 6, SLIDER_SIZE - 12, SLIDER_SIZE - 12, 12, 12));
            sg.setColor(new Color(114, 130, 160));
            sg.fill(new RoundRectangle2D.Double(15, 15, 22, 22, 8, 8));
            sg.dispose();

            return new CaptchaImages(toBase64(bg), toBase64(slider));
        } catch (Exception e) {
            return new CaptchaImages("", "");
        }
    }

    private String toBase64(BufferedImage image) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(image, "png", baos);
        return Base64.getEncoder().encodeToString(baos.toByteArray());
    }

    private record CaptchaImages(String backgroundBase64, String sliderBase64) {}
}
