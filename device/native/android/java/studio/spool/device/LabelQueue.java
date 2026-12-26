package studio.spool.device;

import android.content.Context;
import org.json.JSONArray;
import java.util.HashSet;
import java.util.function.BooleanSupplier;

/** One base proof plus columns of [layer index, ordered replacement strings].
 * Preflight every row before handing a single packet to the Bluetooth writer. */
final class LabelQueue {
    interface Writer {
        void write(byte[] packet, int number) throws Exception;
        void between() throws Exception;
    }

    static int run(Context context, String model, JSONArray args, BooleanSupplier cancel, Writer writer) throws Exception {
        int n = args.getInt(1);
        boolean batch = args.length() == 3;
        if (args.length() < 2 || args.length() > 3 || n < 1 || n > (batch ? 100 : 20))
            throw new IllegalArgumentException("Check the label count.");
        JSONArray config = new JSONArray(args.getJSONArray(0).toString());
        if (config.optInt(7) > 0 && (batch || n != 1))
            throw new IllegalStateException("Use a full roll for batch printing.");
        JSONArray doc = config.getJSONArray(1);
        JSONArray layers = doc.getJSONArray(4);
        JSONArray columns = batch ? args.getJSONArray(2) : new JSONArray();
        if (batch && columns.length() == 0) throw new IllegalArgumentException("Choose a field to change.");
        HashSet<Integer> indices = new HashSet<>();
        for (int c = 0; c < columns.length(); c++) {
            JSONArray column = columns.getJSONArray(c);
            int i = column.getInt(0);
            JSONArray layer = layers.optJSONArray(i);
            if (layer == null || !indices.add(i) || column.getJSONArray(1).length() != n
                    || !layer.getString(0).matches("text|qr|barcode"))
                throw new IllegalArgumentException("Check the batch fields.");
        }
        // Reuse a single bitmap. Only the packed monochrome packets survive this pass.
        PrinterProfile profile = PrinterProfile.from(config.getString(9));
        Raster raster = new Raster(context,doc);
        byte[][] packets = new byte[batch ? n : 1][];
        for (int r = 0; r < packets.length; r++) {
            if (cancel.getAsBoolean()) return 0;
            for (int c = 0; c < columns.length(); c++) {
                JSONArray column = columns.getJSONArray(c);
                String text = column.getJSONArray(1).getString(r);
                JSONArray layer = layers.getJSONArray(column.getInt(0));
                if (text.trim().isEmpty() || text.codePointCount(0, text.length()) > 128 ||
                        ("barcode".equals(layer.getString(0)) && !text.matches("[ -~]{1,80}")))
                    throw new IllegalArgumentException("Check the value on label " + (r+1) + ".");
                layer.put(1,text).put(12,false);
            }
            raster.paint(config);
            if (raster.problem != null || raster.packet == null)
                throw new IllegalArgumentException("Label " + (r+1) + " · " +
                    (raster.problem != null ? raster.problem : "Check the design."));
            packets[r] = profile.job(model,raster.packet);
        }
        int count = 0;
        while (count < n && !cancel.getAsBoolean()) {
            writer.write(packets[batch ? count : 0], count+1);
            count++;
            if (count < n && !cancel.getAsBoolean()) writer.between();
        }
        return count;
    }
}
