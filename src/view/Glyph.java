package view;

import com.formdev.flatlaf.util.UIScale;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

enum Glyph {
    PAW, DASHBOARD, REPORTS, SEARCH, HISTORY, PLUS, ARROW, CHECK;

    Icon icon(Color color) {
        return new Icon() {
            @Override public int getIconWidth() { return UIScale.scale(18); }
            @Override public int getIconHeight() { return UIScale.scale(18); }

            @Override
            public void paintIcon(Component component, Graphics graphics, int x, int y) {
                Graphics2D pen = (Graphics2D) graphics.create();
                try {
                    pen.translate(x, y);
                    pen.scale(getIconWidth() / 18.0, getIconHeight() / 18.0);
                    pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    pen.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    pen.setColor(component.isEnabled() ? color : Theme.MUTED);
                    draw(pen);
                } finally {
                    pen.dispose();
                }
            }
        };
    }

    private void draw(Graphics2D pen) {
        switch (this) {
            case PAW -> {
                pen.fill(new Ellipse2D.Double(4.5, 8.5, 9, 6.5));
                pen.fill(new Ellipse2D.Double(1.8, 5.2, 3, 4.4));
                pen.fill(new Ellipse2D.Double(5.4, 2.7, 3, 4.6));
                pen.fill(new Ellipse2D.Double(9.6, 2.7, 3, 4.6));
                pen.fill(new Ellipse2D.Double(13.2, 5.2, 3, 4.4));
            }
            case DASHBOARD -> {
                for (int y : new int[]{2, 10}) {
                    for (int x : new int[]{2, 10}) {
                        pen.draw(new RoundRectangle2D.Double(x, y, 6, 6, 2, 2));
                    }
                }
            }
            case REPORTS -> {
                pen.draw(new RoundRectangle2D.Double(3, 2, 12, 14, 3, 3));
                line(pen, 6, 6, 12, 6);
                line(pen, 6, 10, 12, 10);
                line(pen, 6, 13, 10, 13);
            }
            case SEARCH -> {
                pen.draw(new Ellipse2D.Double(2, 2, 10, 10));
                line(pen, 11, 11, 16, 16);
            }
            case HISTORY -> {
                pen.draw(new Ellipse2D.Double(2, 2, 14, 14));
                path(pen, 9, 5, 9, 9, 12, 11);
            }
            case PLUS -> {
                line(pen, 4, 9, 14, 9);
                line(pen, 9, 4, 9, 14);
            }
            case ARROW -> {
                line(pen, 3, 9, 15, 9);
                path(pen, 10, 4, 15, 9, 10, 14);
            }
            case CHECK -> path(pen, 3, 9, 7, 13, 15, 5);
        }
    }

    private static void line(Graphics2D pen, int x1, int y1, int x2, int y2) {
        pen.draw(new Line2D.Double(x1, y1, x2, y2));
    }

    private static void path(Graphics2D pen, int x, int y, int midX, int midY, int endX, int endY) {
        Path2D shape = new Path2D.Double();
        shape.moveTo(x, y);
        shape.lineTo(midX, midY);
        shape.lineTo(endX, endY);
        pen.draw(shape);
    }
}
