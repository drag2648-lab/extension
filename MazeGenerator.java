package ch.epfl.cs107.icmaze;

import ch.epfl.cs107.play.math.DiscreteCoordinates;

import java.util.Random;

/**
 * Utility class for generating rectangular mazes (0 = path, 1 = wall)
 * using Recursive Division.
 */
public final class MazeGenerator {

    private static final int WALL = 1;
    private static final int PATH = 0;
    private static final Random random = RandomGenerator.rng;

    private MazeGenerator(){}

    /**
     * Create a maze of given width x height.
     * 0 = path, 1 = wall.
     *
     * @param width width of the maze
     * @param height height of the maze
     * @param difficulty minimal room subdivision size (bigger = easier)
     */
    public static int[][] createMaze(int width, int height, int difficulty) {
        // Safety guards
        if (width < 3) width = 3;
        if (height < 3) height = 3;
        if (difficulty < 2) difficulty = 2;

        // Initialize grid with all paths
        int[][] grid = new int[height][width];

        // Start recursive division on the entire region
        divide(grid, 0, 0, width, height, difficulty);

        return grid;
    }

    /**
     * Recursive division algorithm.
     */
    private static void divide(int[][] grid, int x, int y, int width, int height, int difficulty) {
        // Stop condition: region too small
        if (width <= difficulty || height <= difficulty) {
            return;
        }

        // Choose orientation: prefer longer dimension
        boolean horizontal;
        if (width < height) {
            horizontal = true;
        } else if (width > height) {
            horizontal = false;
        } else {
            horizontal = random.nextBoolean();
        }

        if (horizontal) {
            // Place horizontal wall on odd row
            int wallY = y + randomOdd(height - 2);

            // Create passage on even column
            int passageX = x + randomEven(width - 1);

            // Draw the wall (skip the passage)
            for (int dx = 0; dx < width; dx++) {
                int cellX = x + dx;
                if (cellX == passageX) continue;
                grid[wallY][cellX] = WALL;
            }

            // Recurse on two sub-regions
            divide(grid, x, y, width, wallY - y, difficulty); // Bottom part
            divide(grid, x, wallY + 1, width, y + height - (wallY + 1), difficulty); // Top part

        } else {
            // Place vertical wall on odd column
            int wallX = x + randomOdd(width - 2);

            // Create passage on even row
            int passageY = y + randomEven(height - 1);

            // Draw the wall (skip the passage)
            for (int dy = 0; dy < height; dy++) {
                int cellY = y + dy;
                if (cellY == passageY) continue;
                grid[cellY][wallX] = WALL;
            }

            // Recurse on two sub-regions
            divide(grid, x, y, wallX - x, height, difficulty); // Left part
            divide(grid, wallX + 1, y, x + width - (wallX + 1), height, difficulty); // Right part
        }
    }

    /**
     * Debug printer.
     */
    public static void printMaze(int[][] grid, DiscreteCoordinates start, DiscreteCoordinates end) {
        if (grid == null || grid.length == 0) return;

        int height = grid.length;
        int width = grid[0].length;

        System.out.println("\n=== MAZE " + width + "x" + height + " ===");
        for (int yy = height - 1; yy >= 0; yy--) {
            StringBuilder sb = new StringBuilder();
            for (int xx = 0; xx < width; xx++) {
                if (start != null && xx == start.x && yy == start.y) {
                    sb.append(" S ");
                } else if (end != null && xx == end.x && yy == end.y) {
                    sb.append(" E ");
                } else if (grid[yy][xx] == WALL) {
                    sb.append("███");
                } else {
                    sb.append("   ");
                }
            }
            System.out.println(sb);
        }
        System.out.println("===================\n");
    }

    /**
     * Returns a random odd number in range [1, max].
     */
    private static int randomOdd(int max) {
        if (max <= 1) return 1;
        int count = (max + 1) / 2;  // Number of odd numbers in range
        return 1 + 2 * random.nextInt(count);
    }

    /**
     * Returns a random even number in range [0, max].
     */
    private static int randomEven(int max) {
        if (max < 0) return 0;
        int count = (max / 2) + 1;  // Number of even numbers in range
        return 2 * random.nextInt(count);
    }
}