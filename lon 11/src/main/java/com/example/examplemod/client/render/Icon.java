package com.example.examplemod.client.render;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;

/** Monochrome icons drawn into the same antialiased mask as the type. */
public enum Icon {
    LON, SWORD, BOX, MOVE, EYE, HUD, GEAR, STAR, KEY, SEARCH, CLOSE, BACK, NEXT, DOWN,
    PLUS, MINUS, CHECK, RESET, MOUSE, HEART, SHIELD, PEARL, TOTEM, GEM, POT, APPLE, NETWORK,
    CURSOR, CLOCK, PERSON, HELMET, CHEST, LEGS, BOOTS, ARROW, FOCUS, BOLT, WIND, EDIT, LINK, CROSS,
    TARGET_MARK, AIM_MARK, BLOOM;

    private static Path2D.Float path(int... coords) {
        Path2D.Float path = new Path2D.Float();
        path.moveTo(coords[0], coords[1]);
        for (int i = 2; i < coords.length; i += 2) path.lineTo(coords[i], coords[i + 1]);
        return path;
    }

    void paint(Graphics2D g) {
        g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (this) {
            case LON -> {
                g.fill(path(7, 2, 13, 2, 7, 17, 19, 17, 17, 22, 0, 22));
                g.fill(path(17, 2, 23, 2, 18, 14, 12, 14));
            }
            case SWORD -> {
                g.draw(path(8, 13, 17, 4, 21, 3, 20, 8, 11, 16));
                g.drawLine(5, 11, 13, 19); g.drawLine(8, 16, 4, 20); g.drawLine(3, 19, 5, 21);
            }
            case BOX -> { g.draw(path(12, 2, 21, 7, 21, 17, 12, 22, 3, 17, 3, 7, 12, 2));
                g.draw(path(3, 7, 12, 12, 21, 7)); g.drawLine(12, 12, 12, 22); g.drawLine(8, 5, 16, 9); }
            case MOVE -> { g.draw(path(3, 19, 12, 3, 21, 19, 12, 15, 3, 19)); }
            case EYE -> {
                Path2D.Float eye = path(2, 12); eye.curveTo(7, 2, 17, 2, 22, 12); eye.curveTo(17, 22, 7, 22, 2, 12);
                g.draw(eye); g.drawOval(9, 9, 6, 6);
            }
            case HUD -> { g.drawRoundRect(3, 4, 18, 16, 4, 4); g.drawLine(3, 10, 21, 10); g.drawLine(10, 10, 10, 20); }
            case GEAR -> {
                for (int i = 0; i < 3; i++) {
                    int y = 5 + i * 7, x = i == 1 ? 15 : 8;
                    g.drawLine(3, y, x - 2, y); g.drawLine(x + 2, y, 21, y); g.drawOval(x - 2, y - 2, 4, 4);
                }
            }
            case STAR -> g.draw(path(12, 2, 15, 9, 22, 10, 17, 15, 18, 22, 12, 18, 6, 22, 7, 15, 2, 10, 9, 9, 12, 2));
            case KEY -> { g.drawOval(12, 3, 9, 9); g.draw(path(13, 11, 3, 21, 3, 16)); g.drawLine(7, 17, 9, 19); }
            case SEARCH -> { g.drawOval(3, 3, 13, 13); g.drawLine(15, 15, 21, 21); }
            case CLOSE -> { g.drawLine(6, 6, 18, 18); g.drawLine(18, 6, 6, 18); }
            case BACK -> g.draw(path(15, 5, 8, 12, 15, 19));
            case NEXT -> g.draw(path(9, 5, 16, 12, 9, 19));
            case DOWN -> g.draw(path(5, 9, 12, 16, 19, 9));
            case PLUS -> { g.drawLine(5, 12, 19, 12); g.drawLine(12, 5, 12, 19); }
            case MINUS -> g.drawLine(5, 12, 19, 12);
            case CHECK -> { g.setStroke(new BasicStroke(2.5f, 1, 1)); g.draw(path(4, 12, 10, 18, 20, 6)); }
            case RESET -> { g.drawArc(4, 4, 16, 16, -45, 275); g.draw(path(3, 10, 4, 18, 10, 16)); }
            case MOUSE -> { g.drawRoundRect(5, 2, 14, 20, 13, 13); g.drawLine(12, 6, 12, 10); }
            case HEART -> {
                Path2D.Float heart = path(12, 21); heart.curveTo(-7, 7, 7, -1, 12, 7); heart.curveTo(17, -1, 31, 7, 12, 21); g.fill(heart);
            }
            case SHIELD -> { Path2D.Float shield = path(12, 2, 20, 5, 20, 11);
                shield.quadTo(20, 17, 12, 22); shield.quadTo(4, 17, 4, 11); shield.lineTo(4, 5); shield.closePath(); g.draw(shield); }
            case PEARL -> { g.drawOval(3, 3, 18, 18); g.drawArc(7, 7, 10, 10, 90, 82); }
            case TOTEM -> { g.drawRoundRect(9, 2, 6, 6, 2, 2); g.draw(path(3, 8, 9, 11, 15, 11, 21, 8, 21, 12, 15, 15, 14, 21, 10, 21, 9, 15, 3, 12, 3, 8)); }
            case GEM -> { g.draw(path(12, 2, 21, 12, 12, 22, 3, 12, 12, 2)); g.fill(path(12, 7, 16, 12, 12, 17, 8, 12)); }
            case POT -> { g.draw(path(8, 3, 16, 3, 14, 3, 14, 9, 20, 17, 19, 21, 5, 21, 4, 17, 10, 9, 10, 3)); g.drawLine(8, 14, 16, 14); }
            case APPLE -> { g.drawRoundRect(4, 7, 16, 14, 11, 11); g.draw(path(12, 9, 12, 5, 16, 2)); }
            case NETWORK -> { for (int i = 0; i < 4; i++) g.fillRoundRect(3 + 5 * i, 16 - i * 4, 3, 4 + i * 4, 2, 2); }
            case CURSOR -> g.draw(path(4, 3, 20, 11, 13, 13, 11, 20, 4, 3));
            case CLOCK -> { g.drawOval(3, 3, 18, 18); g.draw(path(12, 7, 12, 12, 15, 14)); }
            case PERSON -> { g.drawOval(8, 3, 8, 8); g.drawArc(4, 14, 16, 13, 0, 180); }
            case HELMET -> g.draw(path(3, 18, 3, 9, 7, 5, 17, 5, 21, 9, 21, 18, 16, 18, 16, 13, 8, 13, 8, 18, 3, 18));
            case CHEST -> g.draw(path(3, 5, 8, 3, 12, 8, 16, 3, 21, 5, 22, 11, 18, 11, 18, 20, 6, 20, 6, 11, 2, 11, 3, 5));
            case LEGS -> g.draw(path(5, 4, 19, 4, 19, 21, 14, 21, 12, 11, 10, 21, 5, 21, 5, 4));
            case BOOTS -> g.draw(path(4, 4, 13, 4, 13, 13, 20, 16, 20, 20, 4, 20, 4, 4));
            case ARROW -> g.fill(path(2, 20, 12, 2, 22, 20, 12, 16));
            case BLOOM -> g.fillOval(3,3,18,18);
            case FOCUS, TARGET_MARK, AIM_MARK -> { g.drawOval(4, 4, 16, 16); g.fillOval(10, 10, 4, 4); for (int i = 0; i < 4; i++) {
                g.drawLine(12, 2, 12, 6); g.rotate(Math.PI / 2, 12, 12);
            }}
            case BOLT -> g.fill(path(14, 1, 4, 14, 11, 14, 10, 23, 21, 9, 14, 9));
            case WIND -> { g.drawLine(3, 8, 12, 8); g.drawArc(9, 2, 6, 6, -90, 240);
                g.drawLine(2, 12, 19, 12); g.drawLine(4, 16, 14, 16); g.drawArc(11, 16, 6, 6, 180, 270); }
            case EDIT -> { g.draw(path(4, 16, 17, 3, 21, 7, 8, 20, 3, 21, 4, 16)); g.drawLine(14, 6, 18, 10); }
            case LINK -> { g.drawRoundRect(2, 8, 9, 8, 6, 6); g.drawRoundRect(13, 8, 9, 8, 6, 6); g.drawLine(8, 12, 16, 12); }
            case CROSS -> { for (int i = 0; i < 4; i++) { g.drawLine(12, 2, 12, 8); g.rotate(Math.PI / 2, 12, 12); } }
        }
    }
}
