package io.github.felipecoletti.fcskyblock;

import io.github.felipecoletti.fcskyblock.domain.Blueprint;
import io.github.felipecoletti.fcskyblock.domain.Blueprint.Spot;
import org.junit.jupiter.api.Test;

import java.io.DataInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** What is in {@code island.nbt}, because a change in it can't be read in a diff. */
class ShippedMapTest {
    @Test
    void isAnIslandInTheShapeOfAnL() throws IOException {
        Map<?, ?> map;

        try (DataInputStream input = new DataInputStream(new GZIPInputStream(
                Objects.requireNonNull(getClass().getResourceAsStream("/island.nbt"))))) {
            byte type = input.readByte();
            input.readUTF();
            map = (Map<?, ?>) read(input, type);
        }

        Map<String, List<Spot>> blocks = new TreeMap<>();

        for (Object entry : (List<?>) map.get("blocks")) {
            Map<?, ?> block = (Map<?, ?>) entry;
            Map<?, ?> kind = (Map<?, ?>) ((List<?>) map.get("palette")).get((int) block.get("state"));
            blocks.computeIfAbsent((String) kind.get("Name"), name -> new ArrayList<>())
                    .add(spot(block.get("pos")));
        }

        Blueprint blueprint = Blueprint.of(spot(map.get("size")), blocks.get("minecraft:bedrock"),
                blocks.get("minecraft:chest"));
        assertEquals(new Blueprint(new Spot(7, 8, 6), new Spot(1, 0, 1), new Spot(1, 3, 5)), blueprint);
        // Three squares of nine blocks, three layers deep.
        assertEquals(27, blocks.get("minecraft:grass_block").size());
        assertEquals(53, blocks.get("minecraft:dirt").size());
        assertEquals(4, blocks.get("minecraft:oak_log").size());
        assertEquals(List.of(), map.get("entities"));
    }

    private static Spot spot(Object position) {
        List<?> numbers = (List<?>) position;

        return new Spot((int) numbers.get(0), (int) numbers.get(1), (int) numbers.get(2));
    }

    /** Reads a value of the format of the game, NBT. Only of the types that a map without items uses. */
    private static Object read(DataInputStream input, byte type) throws IOException {
        return switch (type) {
            case 1 -> input.readByte();
            case 3 -> input.readInt();
            case 8 -> input.readUTF();
            case 9 -> {
                byte kind = input.readByte();
                int size = input.readInt();
                List<Object> list = new ArrayList<>();

                for (int index = 0; index < size; index++) {
                    list.add(read(input, kind));
                }

                yield list;
            }
            case 10 -> {
                Map<String, Object> compound = new LinkedHashMap<>();

                for (byte kind = input.readByte(); kind != 0; kind = input.readByte()) {
                    String name = input.readUTF();
                    compound.put(name, read(input, kind));
                }

                yield compound;
            }
            default -> throw new IOException("unexpected type " + type);
        };
    }
}
