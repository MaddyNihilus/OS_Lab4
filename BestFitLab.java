import javax.swing.*;
import java.awt.*;
import java.util.Arrays;

public class BestFitLab extends JFrame {

    private JTextField blockInput;

    private JTextField processInput;

    private JTextArea outputArea;

    // Constructor => builds and lays out the entire GUI.
    public BestFitLab() {
        setTitle("Best-Fit Memory Allocation");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));

        // --- Input Panel (top section) ---
        // GridLayout(3, 2) => creates 3 rows × 2 columns for label-field pairs
        JPanel inputPanel = new JPanel(new GridLayout(3, 2, 10, 10));
        inputPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 5, 10));

        blockInput = new JTextField();
        processInput = new JTextField();
        JButton runBtn = new JButton("Run Best-Fit Allocation");

        inputPanel.add(new JLabel("Block Sizes (comma-separated):"));
        inputPanel.add(blockInput);
        inputPanel.add(new JLabel("Process Sizes (comma-separated):"));
        inputPanel.add(processInput);
        inputPanel.add(new JLabel()); // empty spacer to balance the grid
        inputPanel.add(runBtn);

        // --- Output Area (center section) ---
        outputArea = new JTextArea();
        outputArea.setFont(new Font("Monospaced", Font.PLAIN, 13)); // fixed-width font for table alignment
        outputArea.setEditable(false);  // prevent users from typing in the results area
        outputArea.setMargin(new Insets(5, 8, 5, 8));

        // Wrap output area in a scroll pane so long results don't get cut off
        JScrollPane scrollPane = new JScrollPane(outputArea);
        scrollPane.setBorder(BorderFactory.createEmptyBorder(0, 10, 10, 10));

        add(inputPanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);

        // Wire the button to the allocation logic
        runBtn.addActionListener(e -> calculateBestFit());

        // --- Window sizing ---
        setMinimumSize(new Dimension(560, 420));
        pack();
        setLocationRelativeTo(null); // center the window on screen
    }

    /**
     * Reads and validates user input, then runs the Best-Fit algorithm.
     * Called every time the "Run" button is clicked.
     */
    private void calculateBestFit() {
        // Guard: both fields must be filled before proceeding
        if (blockInput.getText().isBlank() || processInput.getText().isBlank()) {
            outputArea.setText("Error: Both Block Sizes and Process Sizes must be provided.");
            return;
        }

        try {
            // Parse the comma-separated input strings into integer arrays
            int[] originalBlocks = Arrays.stream(blockInput.getText().split(","))
                    .map(String::trim)
                    .mapToInt(Integer::parseInt)
                    .toArray();

            int[] processes = Arrays.stream(processInput.getText().split(","))
                    .map(String::trim)
                    .mapToInt(Integer::parseInt)
                    .toArray();

            // Validate that all entered values are positive
            for (int b : originalBlocks) {
                if (b <= 0) throw new IllegalArgumentException("Block sizes must be positive integers.");
            }
            for (int p : processes) {
                if (p <= 0) throw new IllegalArgumentException("Process sizes must be positive integers.");
            }

            // Copy blocks so the original sizes are preserved for display after allocation.
            // Without this, repeated runs would use leftover (already reduced) block sizes.
            int[] blocks = Arrays.copyOf(originalBlocks, originalBlocks.length);

            int n = processes.length;   // number of processes
            int m = blocks.length;      // number of memory blocks

            // allocation[i] stores the index of the block assigned to process i.
            // -1 means the process could not be allocated (no suitable block found).
            int[] allocation = new int[n];
            Arrays.fill(allocation, -1);

            // --- Best-Fit Algorithm ---
            // For each process, scan all blocks and pick the smallest block
            // that is still large enough to fit the process.
            for (int i = 0; i < n; i++) {
                int bestIdx = -1; // index of the best (smallest fitting) block found so far

                for (int j = 0; j < m; j++) {
                    // Check if this block can fit the current process
                    if (blocks[j] >= processes[i]) {
                        // Update bestIdx if this block is smaller than the current best
                        if (bestIdx == -1 || blocks[j] < blocks[bestIdx]) {
                            bestIdx = j;
                        }
                    }
                }

                // If a suitable block was found, allocate and reduce its remaining size
                if (bestIdx != -1) {
                    allocation[i] = bestIdx;
                    blocks[bestIdx] -= processes[i]; // consume the process's required space
                }
                // If bestIdx is still -1, the process remains unallocated ("Waiting")
            }

            // Pass both original and post-allocation block sizes to show remaining space
            display(processes, originalBlocks, blocks, allocation);

        } catch (NumberFormatException ex) {
            // Triggered if any input token cannot be parsed as an integer
            outputArea.setText("Error: All values must be integers separated by commas.");
        } catch (IllegalArgumentException ex) {
            // Triggered by our own validation checks above
            outputArea.setText("Error: " + ex.getMessage());
        }
    }

    private void display(int[] processes, int[] originalBlocks, int[] remainingBlocks, int[] allocation) {
        StringBuilder sb = new StringBuilder();

        // Header
        sb.append("BEST-FIT ALLOCATION RESULTS\n");
        sb.append("=".repeat(65)).append("\n");
        sb.append(String.format("%-14s %-14s %-12s %-12s %-10s%n",
                "Process Size", "Block Assigned", "Block Size", "Remaining", "Status"));
        sb.append("-".repeat(65)).append("\n");

        // Counters for the summary line
        int allocated = 0, waiting = 0;

        // Build one row per process
        for (int i = 0; i < processes.length; i++) {
            if (allocation[i] != -1) {
                // Process was successfully allocated — show block details
                int blockNum   = allocation[i] + 1;                  // 1-based block number for readability
                int blockSize  = originalBlocks[allocation[i]];       // original block capacity
                int remaining  = remainingBlocks[allocation[i]];      // space left after this process

                sb.append(String.format("%-14d %-14s %-12d %-12d %-10s%n",
                        processes[i], "Block " + blockNum, blockSize, remaining, "Allocated"));
                allocated++;
            } else {
                // No suitable block found for this process
                sb.append(String.format("%-14d %-14s %-12s %-12s %-10s%n",
                        processes[i], "None", "-", "-", "Waiting"));
                waiting++;
            }
        }

        // Summary footer
        sb.append("=".repeat(65)).append("\n");
        sb.append(String.format("Total Processes: %d  |  Allocated: %d  |  Waiting: %d%n",
                processes.length, allocated, waiting));

        outputArea.setText(sb.toString());
    }

    /**
     * Entry point => launches the GUI on the Event Dispatch Thread (EDT).
     * Swing components must always be created and modified on the EDT
     * to avoid thread-safety issues.
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new BestFitLab().setVisible(true));
    }
}