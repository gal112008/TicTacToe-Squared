import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

/**
 * Ultimate Tic-Tac-Toe in plain Java Swing (no external libraries).
 * Part 1: GameModel  - pure rules, no UI.
 * Part 2: UI         - Swing view that only calls the model.
 *
 * Compile: javac UltimateTicTacToe.java
 * Run:     java UltimateTicTacToe
 */
class UltimateTicTacToe {

    // ===================== GAME MODEL (rules only) =====================
    static class GameModel {
        static final char EMPTY = ' ', X = 'X', O = 'O', DRAW = 'D';
        static final int FREE = -1;

        char[][] cells = new char[9][9]; // [board 0..8][cell 0..8], index = row*3+col
        char[] status = new char[9];     // per mini-board: ' ' open, 'X', 'O', 'D'
        int activeBoard;                 // forced board index, or FREE
        char current;                    // whose turn
        char winner;                     // ' ' ongoing, 'X', 'O', or 'D' for draw

        GameModel() { reset(); }

        void reset() {
            for (int b = 0; b < 9; b++) {
                status[b] = EMPTY;
                for (int c = 0; c < 9; c++) cells[b][c] = EMPTY;
            }
            activeBoard = FREE;
            current = X;
            winner = EMPTY;
        }

        boolean gameOver() { return winner != EMPTY; }

        boolean moveCountIsZero() {
            for (char[] b : cells) for (char ch : b) if (ch != EMPTY) return false;
            return true;
        }

        boolean isValidMove(int b, int c) {
            if (gameOver()) return false;
            if (status[b] != EMPTY) return false;
            if (activeBoard != FREE && activeBoard != b) return false;
            return cells[b][c] == EMPTY;
        }

        /** Applies a move. Returns false (and changes nothing) if illegal. */
        boolean play(int b, int c) {
            if (!isValidMove(b, c)) return false;
            cells[b][c] = current;

            // Mini-board result
            if (hasLine(cells[b], current)) status[b] = current;
            else if (isFull(cells[b])) status[b] = DRAW;

            // Big-board result
            if (hasLine(status, current)) winner = current;
            else if (allSettled()) winner = DRAW;

            // Routing: cell position -> next mini-board; free choice if it's closed
            activeBoard = (status[c] == EMPTY) ? c : FREE;

            if (!gameOver()) current = (current == X) ? O : X;
            return true;
        }

        private static final int[][] LINES = {
                {0,1,2},{3,4,5},{6,7,8},{0,3,6},{1,4,7},{2,5,8},{0,4,8},{2,4,6}
        };

        static boolean hasLine(char[] g, char p) {
            for (int[] l : LINES)
                if (g[l[0]] == p && g[l[1]] == p && g[l[2]] == p) return true;
            return false;
        }

        static boolean isFull(char[] g) {
            for (char ch : g) if (ch == EMPTY) return false;
            return true;
        }

        private boolean allSettled() {
            for (char s : status) if (s == EMPTY) return false;
            return true;
        }
    }

    // ============================== UI ==============================
    static final Color BG        = new Color(0x2B2D42);
    static final Color CELL      = new Color(0xF4F1EA);
    static final Color CELL_HOT  = new Color(0xFFF3B0);   // playable cell
    static final Color X_COLOR   = new Color(0xD1495B);
    static final Color O_COLOR   = new Color(0x00798C);
    static final Color THICK     = new Color(0x2B2D42);
    static final Color ACTIVE    = new Color(0xEDAE49);
    static final Color DRAW_TINT = new Color(0x9A9A9A);

    /** Mini-board panel that paints a big badge over its buttons when claimed. */
    static class MiniBoard extends JPanel {
        private static final long serialVersionUID = 1L;
        char claimed = GameModel.EMPTY;

        MiniBoard() { super(new GridLayout(3, 3, 2, 2)); }

        @Override public void paint(Graphics g) {
            super.paint(g); // children first, then the overlay
            if (claimed == GameModel.EMPTY) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color base = claimed == GameModel.X ? X_COLOR
                    : claimed == GameModel.O ? O_COLOR : DRAW_TINT;
            g2.setColor(new Color(base.getRed(), base.getGreen(), base.getBlue(), 170));
            g2.fillRect(0, 0, getWidth(), getHeight());
            String s = claimed == GameModel.DRAW ? "=" : String.valueOf(claimed);
            g2.setFont(new Font("SansSerif", Font.BOLD, Math.min(getWidth(), getHeight()) * 3 / 4));
            FontMetrics fm = g2.getFontMetrics();
            g2.setColor(Color.WHITE);
            g2.drawString(s, (getWidth() - fm.stringWidth(s)) / 2,
                    (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    private final GameModel model = new GameModel();
    private final MiniBoard[] boards = new MiniBoard[9];
    private final JButton[][] buttons = new JButton[9][9];
    private final JLabel statusLabel = new JLabel("", SwingConstants.CENTER);
    private final JLabel hintLabel = new JLabel("", SwingConstants.CENTER);

    private UltimateTicTacToe() {
        JFrame frame = new JFrame("Ultimate Tic-Tac-Toe");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.getContentPane().setBackground(BG);
        frame.setLayout(new BorderLayout(0, 6));

        // Top bar: status + hint + New Game
        JPanel top = new JPanel(new BorderLayout(10, 0));
        top.setBackground(BG);
        top.setBorder(BorderFactory.createEmptyBorder(10, 12, 4, 12));
        JPanel labels = new JPanel(new GridLayout(2, 1));
        labels.setOpaque(false);
        statusLabel.setFont(new Font("SansSerif", Font.BOLD, 20));
        hintLabel.setFont(new Font("SansSerif", Font.PLAIN, 14));
        hintLabel.setForeground(new Color(0xD9D9D9));
        labels.add(statusLabel);
        labels.add(hintLabel);
        JButton newGame = new JButton("New Game");
        newGame.setFocusPainted(false);
        newGame.addActionListener(e -> { model.reset(); refresh(); });
        top.add(labels, BorderLayout.CENTER);
        top.add(newGame, BorderLayout.EAST);
        frame.add(top, BorderLayout.NORTH);

        // 3x3 outer grid of mini-boards (thick gaps = bg showing through)
        JPanel outer = new JPanel(new GridLayout(3, 3, 8, 8));
        outer.setBackground(THICK);
        outer.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        for (int b = 0; b < 9; b++) {
            MiniBoard mb = new MiniBoard();
            mb.setBackground(new Color(0x8D99AE));
            mb.setBorder(BorderFactory.createLineBorder(THICK, 3));
            boards[b] = mb;
            for (int c = 0; c < 9; c++) {
                JButton btn = new JButton();
                btn.setFont(new Font("SansSerif", Font.BOLD, 28));
                btn.setFocusPainted(false);
                btn.setMargin(new Insets(0, 0, 0, 0));
                btn.setOpaque(true);
                // Basic UI so background/foreground colors are honored on every platform
                btn.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
                    @Override public void paint(Graphics g, JComponent comp) {
                        g.setColor(comp.getBackground());
                        g.fillRect(0, 0, comp.getWidth(), comp.getHeight());
                        super.paint(g, comp);
                    }
                });
                btn.setBorder(BorderFactory.createLineBorder(new Color(0xB8B8B8), 1));
                final int bb = b, cc = c;
                btn.addActionListener(e -> onCellClicked(bb, cc));
                buttons[b][c] = btn;
                mb.add(btn);
            }
            outer.add(mb);
        }
        frame.add(outer, BorderLayout.CENTER);

        frame.setSize(640, 720);
        frame.setMinimumSize(new Dimension(450, 520));
        frame.setLocationRelativeTo(null);
        refresh();
        frame.setVisible(true);
    }

    private void onCellClicked(int b, int c) {
        if (model.play(b, c)) refresh(); // invalid clicks are simply ignored
    }

    private static String boardName(int b) {
        String[] r = {"Top", "Middle", "Bottom"};
        String[] c = {"Left", "Center", "Right"};
        if (b == 4) return "Center";
        return r[b / 3] + "-" + c[b % 3];
    }

    /** Redraws everything from the model. */
    private void refresh() {
        // Banner / hint
        if (model.gameOver()) {
            if (model.winner == GameModel.DRAW) {
                statusLabel.setText("It's a draw!");
                statusLabel.setForeground(Color.WHITE);
            } else {
                statusLabel.setText("Player " + model.winner + " wins the match!");
                statusLabel.setForeground(model.winner == GameModel.X ? X_COLOR : O_COLOR);
            }
            hintLabel.setText("Press New Game to play again");
        } else {
            statusLabel.setText("Player " + model.current + "'s turn");
            statusLabel.setForeground(model.current == GameModel.X ? new Color(0xFF7B8E) : new Color(0x4FD1E8));
            if (model.activeBoard == GameModel.FREE) {
                hintLabel.setText(model.moveCountIsZero()
                        ? "Play anywhere to start"
                        : "Any open board \u2014 your target board is already claimed!");
            } else {
                hintLabel.setText("Play in the " + boardName(model.activeBoard) + " board");
            }
        }

        // Boards and cells
        for (int b = 0; b < 9; b++) {
            boolean open = model.status[b] == GameModel.EMPTY;
            boolean playable = !model.gameOver() && open
                    && (model.activeBoard == GameModel.FREE || model.activeBoard == b);
            boards[b].claimed = model.status[b];
            boards[b].setBorder(BorderFactory.createLineBorder(playable ? ACTIVE : THICK, playable ? 5 : 3));
            for (int c = 0; c < 9; c++) {
                JButton btn = buttons[b][c];
                char v = model.cells[b][c];
                btn.setText(v == GameModel.EMPTY ? "" : String.valueOf(v));
                btn.setBackground(playable && v == GameModel.EMPTY ? CELL_HOT : CELL);
                Color fg = v == GameModel.X ? X_COLOR : O_COLOR;
                btn.setForeground(fg);
                // Occupied/closed cells stay "enabled" so colors render reliably;
                // the model rejects those clicks.
            }
            boards[b].repaint();
        }
    }

    public static void main(String[] args) {
        if (args.length > 0 && args[0].equals("--selftest")) { selfTest(); return; }
        SwingUtilities.invokeLater(UltimateTicTacToe::new);
    }

    // Headless rule checks: java UltimateTicTacToe --selftest
    private static void selfTest() {
        GameModel m = new GameModel();
        check(m.play(4, 0), "first move anywhere");
        check(m.activeBoard == 0 && m.current == 'O', "routed to board 0, O to move");
        check(!m.play(3, 0), "cannot play outside forced board");
        check(m.play(0, 0), "O plays cell 0 of board 0");
        check(m.activeBoard == 0 && m.current == 'X', "O in cell 0 sends X back to board 0");

        // Win mini-board 0 for X, then route to a closed board -> free choice
        m = new GameModel();
        m.cells[0][0] = 'X'; m.cells[0][1] = 'X';
        m.current = 'X'; m.activeBoard = 0;
        check(m.play(0, 2), "X completes top row of board 0");
        check(m.status[0] == 'X', "board 0 claimed by X");
        check(m.activeBoard == 2 && m.current == 'O', "routed to board 2");

        m = new GameModel();
        m.status[5] = 'O'; m.current = 'X'; m.activeBoard = 1;
        check(m.play(1, 5), "play cell 5");
        check(m.activeBoard == GameModel.FREE, "destination closed -> free choice");

        // Big-board win
        m = new GameModel();
        m.status[0] = 'X'; m.status[1] = 'X';
        m.cells[2][0] = 'X'; m.cells[2][1] = 'X';
        m.current = 'X'; m.activeBoard = 2;
        check(m.play(2, 2), "X wins board 2");
        check(m.winner == 'X' && !m.play(3, 0), "X wins match; no further moves");

        // Mini-board draw
        m = new GameModel();
        String d = "XOXXOOOXX"; // no line
        for (int i = 0; i < 8; i++) m.cells[0][i] = d.charAt(i);
        m.current = 'X'; m.activeBoard = 0;
        check(!GameModel.hasLine(new char[]{'X','O','X','X','O','O','O','X','X'}, 'X'), "draw pattern has no X line");
        m.play(0, 8);
        check(m.status[0] == 'D', "full board without line = draw");
        System.out.println("All self-tests passed.");
    }

    private static void check(boolean ok, String msg) {
        if (!ok) { System.out.println("FAIL: " + msg); System.exit(1); }
        System.out.println("ok: " + msg);
    }
}