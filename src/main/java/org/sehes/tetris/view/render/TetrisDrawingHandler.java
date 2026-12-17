package org.sehes.tetris.view.render;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.sehes.tetris.config.GameParameters;
import org.sehes.tetris.model.*;

import javax.swing.*;
import java.awt.*;
import java.awt.font.GlyphVector;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;

/**
 * The TetrisDrawingHandler class is responsible for rendering the game state
 * onto the screen. It provides methods to initialize the graphics context, draw
 * the game grid, and render the current Tetromino piece based on the game
 * board's state. The drawing handler interacts with the GameManager to retrieve
 * necessary information about the game state and ensures that the visual
 * representation of the game is accurate and up to date.
 */
@NullMarked
public class TetrisDrawingHandler implements Painter<GameSnapshot> {
    private static final Color GAME_OVER_TOP = new Color(255, 245, 190);
    private static final Color GAME_OVER_MID = new Color(245, 184, 65);
    private static final Color GAME_OVER_BOT = new Color(217, 93, 30);
    private static final Color GAME_OVER_OUTLINE = new Color(55, 14, 6);
    private static final float[] GAME_OVER_GRADIENT_STOPS = {0.0f, 0.35f, 0.65f, 1.0f};
    private static final Color[] GAME_OVER_GRADIENT_COLORS = {
            GAME_OVER_TOP, GAME_OVER_TOP, GAME_OVER_MID, GAME_OVER_BOT
    };
    private static final Stroke GAME_OVER_OUTLINE_STROKE = new BasicStroke(
            4f, BasicStroke.CAP_SQUARE, BasicStroke.JOIN_MITER);
    private static final Color BLACK_BOTTOM_OL = new Color(0, 0, 0, 150);
    private static final Color GRAY_UP_OL = new Color(255, 255, 255, 20);
    private static final Color FONT_CREAM = new Color(255, 243, 176);
    private static final Color START_COLOR = new Color(250, 187, 100);
    private static final Color SHADOW_FONT_C = new Color(140, 40, 10, 255);
    private static final int OVERLAY_TEXT_GAP = 10;
    private static final float OVERLAY_FONT_S = 48f;
    private static final float OVERLAY_TEXT_SHADOW_OFFSET = OVERLAY_FONT_S / 8;

    private enum OverlayTextLayout {HORIZONTAL, VERTICAL}

    @FunctionalInterface
    private interface OverlayPartPainter {
        void draw(Graphics2D g, String text, int x, int baseline);
    }

    private final BufferedImage boardImg;
    private final RenderingHints renderingHints;
    private final AssetsManager assets;
    private final Font overlayFont;
    private final BufferedImage overlayImg;

    public TetrisDrawingHandler(RenderingHints renderingHints, AssetsManager assets) {
        this.assets = assets;
        this.renderingHints = renderingHints;
        boardImg = new BufferedImage(GameParameters.COLUMNS * Config.BLOCK_SIZE,
                GameParameters.VISIBLE_ROWS * Config.BLOCK_SIZE, BufferedImage.TYPE_INT_ARGB);

        this.overlayFont = assets.getPS2PFont().deriveFont(OVERLAY_FONT_S);
        overlayImg = createOverlay(boardImg.getWidth(), boardImg.getHeight());
    }

    @Override
    public void paint(Graphics2D g, @Nullable GameSnapshot snapshot, int width, int height) {
        if (snapshot == null) {
            drawOverlayText(g, width, height, START_COLOR, OverlayTextLayout.VERTICAL, "PRESS", "ENTER");
            return;
        }
        drawGameState(g, snapshot);
        switch (snapshot.gState()) {
            case PAUSED -> drawOverlayText(g, width, height, FONT_CREAM, OverlayTextLayout.HORIZONTAL, "PAUSE");
            case GAME_OVER -> drawOverlay(g, width, height, OverlayTextLayout.VERTICAL, this::drawGameOverTextPart, "GAME", "OVER");
            default -> {//skip
            }
        }
    }

    private void paintGameBoard(Graphics2D g2d, BoardView boardView, boolean isBoardDirty) {
        if (isBoardDirty) {
            bakeBoardImg(boardView);
        }
        g2d.drawImage(boardImg, 0, 0, null);
    }

    /**
     * Bakes the game board image based on the current board view.
     *
     * @param boardView the current board view
     * @throws NullPointerException if the board view is null
     */
    private void bakeBoardImg(BoardView boardView) {
        Graphics2D g2d = boardImg.createGraphics();
        g2d.setRenderingHints(renderingHints);
        g2d.setComposite(AlphaComposite.Clear);
        g2d.fillRect(0, 0, boardImg.getWidth(), boardImg.getHeight());
        g2d.setComposite(AlphaComposite.SrcOver);
        for (int row = boardView.getHeight() - 1; row >= GameParameters.HIDDEN_ROWS; row--) {
            for (int col = boardView.getWidth() - 1; col >= 0; col--) {
                TetrominoType content = boardView.getBlockContent(row, col);
                if (content != null && content != TetrominoType.NON) {
                    int x = col * Config.BLOCK_SIZE;
                    int y = (row - GameParameters.HIDDEN_ROWS) * Config.BLOCK_SIZE;
                    g2d.drawImage(assets.getTile(content), x, y, null);
                }
            }
        }
        g2d.dispose();
    }

    private void drawGameState(Graphics2D g, GameSnapshot snapshot) {
        final BoardView board = snapshot.boardView();
        final boolean wasBoardDirty = snapshot.isBoardDirty();
        paintGameBoard(g, board, wasBoardDirty);
        snapshot.currentTetromino().ifPresent(tetromino -> drawCurrentTetromino(g, tetromino, snapshot.ghostDistance(), snapshot.ghostType(), snapshot.lockTime()));
    }

    /**
     * Draws the current Tetromino on the given Graphics2D object.
     * The Tetromino is drawn with its assigned color and at its current position
     * on the game board, specified by its pixel coordinates.
     * <p>
     *
     * @param g2d the Graphics2D object to draw on
     * @param t   the Tetromino to draw - cannot be null
     */
    private void drawCurrentTetromino(Graphics2D g2d, Tetromino t, int ghostDistance, GhostType ghostType, @Nullable Double lockTime) {
        if (ghostType != GhostType.NONE)
            drawGhostMino(g2d, t, ghostDistance, ghostType); // draw first so the real block is draw over not otherwise around
        final var tile = assets.getTile(t.getType());
        final int originX = getOriginX(t, tile);
        final int originY = getOriginY(t, tile);
        TetrominoRenderer.drawMinoAt(g2d, t.getStateCord(), tile, originX, originY, 0);

        if (lockTime != null) {
            TetrominoRenderer.lockDelayAnimation(g2d, lockTime, t.getStateCord(), tile, originX, originY);
        }
    }

    private void drawGhostMino(Graphics2D g2d, Tetromino t, int ghostOffset, GhostType ghostType) {
        final var PIXEL_OFFSET = ghostOffset * Config.BLOCK_SIZE;
        BufferedImage tile = assets.getGhostTile(ghostType);
        final int originX = getOriginX(t, tile);
        final int originY = getOriginY(t, tile);
        TetrominoRenderer.drawMinoAt(g2d, t.getStateCord(), tile, originX, originY, PIXEL_OFFSET);

    }

    private int getOriginX(Tetromino t, BufferedImage tile) {
        return t.getPositionX() * tile.getWidth();
    }

    private int getOriginY(Tetromino t, BufferedImage tile) {
        return (t.getPositionY() - GameParameters.HIDDEN_ROWS) * tile.getHeight();
    }

    private BufferedImage createOverlay(int width, int height) {
        BufferedImage ovrlImg = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = ovrlImg.createGraphics();
        g2d.setRenderingHints(renderingHints);
        g2d.setColor(BLACK_BOTTOM_OL);
        g2d.fillRect(0, 0, width, height);
        g2d.setColor(GRAY_UP_OL);
        for (int y = 0; y < height; y += 2) {
            for (int x = 0; x < width; x += 2) {
                g2d.fillRect(x, y, 1, 1);
            }
        }
        g2d.dispose();
        return ovrlImg;
    }

    private void drawOverlayText(Graphics2D g, int width, int height, Paint textColor, OverlayTextLayout layout, String... parts) {
        drawOverlay(g, width, height, layout, (gfx, text, x, baseline) -> drawOverlayTextPart(gfx, text, x, baseline, textColor), parts);
    }

    private void drawOverlay(Graphics2D g, int width, int height, OverlayTextLayout layout,
                             OverlayPartPainter partPainter, String... parts) {
        if (parts.length == 0) {
            return;
        }
        Graphics2D overlayGraphics = (Graphics2D) g.create();
        try {
            overlayGraphics.drawImage(overlayImg, 0, 0, width, height, null);
            overlayGraphics.setFont(overlayFont);

            FontMetrics fm = overlayGraphics.getFontMetrics();
            drawOverlayTextParts(overlayGraphics, width, height, layout, fm, partPainter, parts);
        } finally {
            overlayGraphics.dispose();
        }
    }

    private void drawOverlayTextParts(Graphics2D g, int width, int height, OverlayTextLayout layout,
                                      FontMetrics fm, OverlayPartPainter partPainter, String[] parts) {
        if (layout == OverlayTextLayout.HORIZONTAL) {
            drawHorizontalOverlayTextParts(g, width, height, fm, partPainter, parts);
        } else {
            drawVerticalOverlayTextParts(g, width, height, fm, partPainter, parts);
        }
    }

    private void drawHorizontalOverlayTextParts(Graphics2D g, int width, int height,
                                                FontMetrics fm, OverlayPartPainter partPainter, String[] parts) {
        int x = (width - getTotalTextWidth(fm, parts)) / 2;
        int baseline = getCenteredBaseline(height, fm);
        for (String part : parts) {
            partPainter.draw(g, part, x, baseline);
            x += fm.stringWidth(part) + OVERLAY_TEXT_GAP;
        }
    }

    private void drawVerticalOverlayTextParts(Graphics2D g, int width, int height,
                                              FontMetrics fm, OverlayPartPainter partPainter, String[] parts) {
        int totalHeight = getTotalTextHeight(fm, parts.length);
        int baseline = (height - totalHeight) / 2 + fm.getAscent();
        for (String part : parts) {
            int x = (width - fm.stringWidth(part)) / 2;
            partPainter.draw(g, part, x, baseline);
            baseline += fm.getHeight() + OVERLAY_TEXT_GAP;
        }
    }

    private void drawGameOverTextPart(Graphics2D g, String text, int x, int baseline) {
        if (text.isBlank()) {
            return;
        }
        GlyphVector gv = g.getFont().createGlyphVector(g.getFontRenderContext(), text);
        Shape faceShape = gv.getOutline((float) x, (float) baseline);
        Rectangle2D bounds = faceShape.getBounds2D();
        if (bounds.isEmpty()) {
            return;
        }
        Shape shadowShape = AffineTransform.getTranslateInstance(OVERLAY_TEXT_SHADOW_OFFSET, OVERLAY_TEXT_SHADOW_OFFSET)
                .createTransformedShape(faceShape);

        float topY = (float) bounds.getMinY();
        float bottomY = Math.max(topY + 1f, (float) bounds.getMaxY());

        // Outline both shadow and face so the bright cream top stays crisp over any block color.
        g.setStroke(GAME_OVER_OUTLINE_STROKE);
        g.setColor(GAME_OVER_OUTLINE);
        g.draw(shadowShape);

        g.setColor(SHADOW_FONT_C);
        g.fill(shadowShape);

        g.setColor(GAME_OVER_OUTLINE);
        g.draw(faceShape);

        g.setPaint(new LinearGradientPaint(0f, topY, 0f, bottomY,
                GAME_OVER_GRADIENT_STOPS, GAME_OVER_GRADIENT_COLORS));
        g.fill(faceShape);
    }

    private int getTotalTextWidth(FontMetrics fm, String[] parts) {
        int totalWidth = OVERLAY_TEXT_GAP * (parts.length - 1);
        for (String part : parts) {
            totalWidth += fm.stringWidth(part);
        }
        return totalWidth;
    }

    private int getTotalTextHeight(FontMetrics fm, int lineCount) {
        return fm.getHeight() * lineCount + OVERLAY_TEXT_GAP * (lineCount - 1);
    }

    private int getCenteredBaseline(int height, FontMetrics fm) {
        return (height - fm.getHeight()) / 2 + fm.getAscent();
    }

    private void drawOverlayTextPart(Graphics2D g, String text, int x, int baseline, Paint textColor) {
        g.setColor(SHADOW_FONT_C);
        g.drawString(text, x + OVERLAY_TEXT_SHADOW_OFFSET, baseline + OVERLAY_TEXT_SHADOW_OFFSET);
        g.setPaint(textColor);
        g.drawString(text, x, baseline);
    }

}

