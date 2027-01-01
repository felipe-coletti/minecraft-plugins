package io.github.felipecoletti.fcskyblock.domain;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CellTest {
    @Test
    void theSpiralFillsEverySquareWithoutRepeating() {
        Set<Cell> cells = new HashSet<>();
        Cell previous = Cell.of(1);

        for (long number = 1; number <= 101 * 101; number++) {
            Cell cell = Cell.of(number);
            assertTrue(cells.add(cell), "repeated: " + number);
            assertTrue(Math.abs(cell.x() - previous.x()) + Math.abs(cell.z() - previous.z()) <= 1, "jump: " + number);
            previous = cell;
        }

        assertTrue(cells.stream().allMatch(cell -> Math.abs(cell.x()) <= 50 && Math.abs(cell.z()) <= 50));
        assertThrows(IllegalArgumentException.class, () -> Cell.of(0));
    }

    @Test
    void everyBlockIsInTheCellWithTheNearestCenter() {
        for (Cell cell : new Cell[] {new Cell(0, 0), new Cell(-3, 2), new Cell(5, -7)}) {
            assertEquals(cell, Cell.at(cell.centerX(), cell.centerZ()));
            assertEquals(cell, Cell.at(cell.centerX() - 256, cell.centerZ() + 255));
            assertEquals(new Cell(cell.x() + 1, cell.z()), Cell.at(cell.centerX() + 256, cell.centerZ()));
            assertEquals(new Cell(cell.x(), cell.z() - 1), Cell.at(cell.centerX(), cell.centerZ() - 257));
        }
    }

    @Test
    void theIslandIsBuiltInTheMiddleChunk() {
        for (Cell cell : new Cell[] {new Cell(0, 0), new Cell(-3, 2)}) {
            assertEquals(new Plot(0, 0), cell.plotAt(cell.centerX() - 8, cell.centerZ() + 7));
            assertEquals(new Plot(-1, 1), cell.plotAt(cell.centerX() - 9, cell.centerZ() + 8));
            Plot plot = new Plot(-2, 3);
            assertEquals(plot, cell.plotAt(cell.firstX(plot), cell.firstZ(plot)));
            assertEquals(plot, cell.plotAt(cell.firstX(plot) + 15, cell.firstZ(plot) + 15));
        }
    }
}
