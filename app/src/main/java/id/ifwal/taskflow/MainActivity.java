
package id.ifwal.taskflow;

import android.Manifest;
import android.app.AlarmManager;
import android.app.DatePickerDialog;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;
import java.util.UUID;

public class MainActivity extends AppCompatActivity {

    private TextView tvTotalTugas;
    private TextView tvTugasSelesai;
    private TextView tvBelumSelesai;

    private Button btnTambahTugas;
    private LinearLayout containerTugas;

    private final ArrayList<Task> daftarTugas = new ArrayList<>();

    private static class Task {
        String id;
        String nama;
        boolean selesai;
        long alarmAt;

        Task(String nama) {
            this.id = UUID.randomUUID().toString();
            this.nama = nama;
            this.selesai = false;
            this.alarmAt = 0;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvTotalTugas = findViewById(R.id.tvTotalTugas);
        tvTugasSelesai = findViewById(R.id.tvTugasSelesai);
        tvBelumSelesai = findViewById(R.id.tvBelumSelesai);

        btnTambahTugas = findViewById(R.id.btnTambahTugas);
        containerTugas = findViewById(R.id.containerTugas);

        mintaIzinNotifikasi();

        loadTasks();

        // Memasang kembali alarm yang masih berlaku
        for (Task tugas : daftarTugas) {
            if (tugas.alarmAt > System.currentTimeMillis()
                    && !tugas.selesai) {
                jadwalkanAlarm(tugas);
            }
        }

        btnTambahTugas.setOnClickListener(v ->
                tampilkanDialogTambah());

        tampilkanDaftarTugas();
    }

    // =====================================
    // IZIN NOTIFIKASI
    // =====================================

    private void mintaIzinNotifikasi() {

        if (Build.VERSION.SDK_INT >= 33) {

            if (checkSelfPermission(
                    Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {

                requestPermissions(
                        new String[]{
                                Manifest.permission.POST_NOTIFICATIONS
                        },
                        101
                );
            }
        }
    }

    // =====================================
    // TAMBAH AKTIVITAS
    // =====================================

    private void tampilkanDialogTambah() {

        EditText input = new EditText(this);
        input.setHint("Masukkan nama aktivitas");
        input.setTextColor(Color.WHITE);
        input.setHintTextColor(Color.GRAY);
        input.setPadding(35, 25, 35, 25);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Tambah Aktivitas")
                .setMessage("Apa yang ingin kamu kerjakan?")
                .setView(input)
                .setPositiveButton("Tambah", null)
                .setNegativeButton("Batal", null)
                .create();

        dialog.setOnShowListener(d -> {

            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setOnClickListener(v -> {

                        String nama = input.getText()
                                .toString().trim();

                        if (nama.isEmpty()) {
                            input.setError("Nama aktivitas harus diisi");
                            return;
                        }

                        daftarTugas.add(new Task(nama));

                        saveTasks();
                        tampilkanDaftarTugas();

                        Toast.makeText(this,
                                "Aktivitas berhasil ditambahkan",
                                Toast.LENGTH_SHORT).show();

                        dialog.dismiss();
                    });
        });

        dialog.show();
    }

    // =====================================
    // EDIT AKTIVITAS
    // =====================================

    private void tampilkanDialogEdit(int posisi) {

        Task tugas = daftarTugas.get(posisi);

        EditText input = new EditText(this);
        input.setText(tugas.nama);
        input.setTextColor(Color.WHITE);
        input.setPadding(35, 25, 35, 25);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Edit Aktivitas")
                .setView(input)
                .setPositiveButton("Simpan", null)
                .setNegativeButton("Batal", null)
                .create();

        dialog.setOnShowListener(d -> {

            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setOnClickListener(v -> {

                        String nama = input.getText()
                                .toString().trim();

                        if (nama.isEmpty()) {
                            input.setError("Nama tidak boleh kosong");
                            return;
                        }

                        tugas.nama = nama;

                        if (tugas.alarmAt > System.currentTimeMillis()
                                && !tugas.selesai) {
                            jadwalkanAlarm(tugas);
                        }

                        saveTasks();
                        tampilkanDaftarTugas();

                        Toast.makeText(this,
                                "Aktivitas berhasil diperbarui",
                                Toast.LENGTH_SHORT).show();

                        dialog.dismiss();
                    });
        });

        dialog.show();
    }

    // =====================================
    // HAPUS AKTIVITAS
    // =====================================

    private void konfirmasiHapus(int posisi) {

        new AlertDialog.Builder(this)
                .setTitle("Hapus Aktivitas")
                .setMessage("Apakah kamu yakin ingin menghapus aktivitas ini?")
                .setPositiveButton("Hapus", (d, w) -> {

                    Task tugas = daftarTugas.get(posisi);

                    batalkanAlarm(tugas);

                    daftarTugas.remove(posisi);

                    saveTasks();
                    tampilkanDaftarTugas();

                    Toast.makeText(this,
                            "Aktivitas berhasil dihapus",
                            Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    // =====================================
    // MENU AKTIVITAS
    // =====================================

    private void tampilkanMenuTugas(int posisi) {

        String[] pilihan = {
                "Edit Aktivitas",
                "Atur Alarm Pengingat",
                "Batalkan Alarm",
                "Hapus Aktivitas"
        };

        new AlertDialog.Builder(this)
                .setTitle("Kelola Aktivitas")
                .setItems(pilihan, (dialog, which) -> {

                    if (which == 0) {

                        tampilkanDialogEdit(posisi);

                    } else if (which == 1) {

                        tampilkanPengaturanAlarm(posisi);

                    } else if (which == 2) {

                        batalkanAlarm(daftarTugas.get(posisi));

                        saveTasks();
                        tampilkanDaftarTugas();

                        Toast.makeText(this,
                                "Alarm berhasil dibatalkan",
                                Toast.LENGTH_SHORT).show();

                    } else if (which == 3) {

                        konfirmasiHapus(posisi);
                    }
                })
                .setNegativeButton("Tutup", null)
                .show();
    }

    // =====================================
    // PENGATURAN ALARM
    // =====================================

    private void tampilkanPengaturanAlarm(int posisi) {

        Calendar calendar = Calendar.getInstance();

        DatePickerDialog datePicker =
                new DatePickerDialog(this,
                        (view, year, month, day) -> {

                            calendar.set(Calendar.YEAR, year);
                            calendar.set(Calendar.MONTH, month);
                            calendar.set(Calendar.DAY_OF_MONTH, day);

                            TimePickerDialog timePicker =
                                    new TimePickerDialog(this,
                                            (timeView, hour, minute) -> {

                                                calendar.set(Calendar.HOUR_OF_DAY, hour);
                                                calendar.set(Calendar.MINUTE, minute);
                                                calendar.set(Calendar.SECOND, 0);
                                                calendar.set(Calendar.MILLISECOND, 0);

                                                long waktu =
                                                        calendar.getTimeInMillis();

                                                if (waktu <= System.currentTimeMillis()) {
                                                    Toast.makeText(this,
                                                            "Pilih waktu yang akan datang",
                                                            Toast.LENGTH_SHORT).show();
                                                    return;
                                                }

                                                Task tugas =
                                                        daftarTugas.get(posisi);

                                                tugas.alarmAt = waktu;

                                                jadwalkanAlarm(tugas);

                                                saveTasks();
                                                tampilkanDaftarTugas();

                                                Toast.makeText(this,
                                                        "Pengingat berhasil dipasang",
                                                        Toast.LENGTH_LONG).show();

                                            },
                                            calendar.get(Calendar.HOUR_OF_DAY),
                                            calendar.get(Calendar.MINUTE),
                                            true);

                            timePicker.show();

                        },
                        calendar.get(Calendar.YEAR),
                        calendar.get(Calendar.MONTH),
                        calendar.get(Calendar.DAY_OF_MONTH));

        datePicker.getDatePicker().setMinDate(
                System.currentTimeMillis() - 1000);

        datePicker.show();
    }

    // =====================================
    // MENJADWALKAN ALARM
    // =====================================

    private void jadwalkanAlarm(Task tugas) {

        AlarmManager alarmManager =
                (AlarmManager) getSystemService(ALARM_SERVICE);

        Intent intent = new Intent(this, ReminderReceiver.class);

        intent.putExtra("namaTugas", tugas.nama);
        intent.putExtra("notificationId", tugas.id.hashCode());

        PendingIntent pendingIntent =
                PendingIntent.getBroadcast(
                        this,
                        tugas.id.hashCode(),
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT |
                                PendingIntent.FLAG_IMMUTABLE
                );

        try {

            alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    tugas.alarmAt,
                    pendingIntent
            );

        } catch (SecurityException e) {

            Toast.makeText(this,
                    "Tidak dapat memasang alarm",
                    Toast.LENGTH_SHORT).show();
        }
    }

    // =====================================
    // MEMBATALKAN ALARM
    // =====================================

    private void batalkanAlarm(Task tugas) {

        AlarmManager alarmManager =
                (AlarmManager) getSystemService(ALARM_SERVICE);

        Intent intent = new Intent(this, ReminderReceiver.class);

        PendingIntent pendingIntent =
                PendingIntent.getBroadcast(
                        this,
                        tugas.id.hashCode(),
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT |
                                PendingIntent.FLAG_IMMUTABLE
                );

        alarmManager.cancel(pendingIntent);
        pendingIntent.cancel();

        tugas.alarmAt = 0;
    }

    // =====================================
    // MENAMPILKAN DAFTAR AKTIVITAS
    // =====================================

    private void tampilkanDaftarTugas() {

        containerTugas.removeAllViews();

        containerTugas.setGravity(Gravity.START);
        containerTugas.setPadding(
                dp(14), dp(14), dp(14), dp(14));

        if (daftarTugas.isEmpty()) {

            containerTugas.setGravity(Gravity.CENTER);

            TextView kosong = new TextView(this);

            kosong.setText(
                    "📝\n\nBelum Ada Aktivitas\n\nTambahkan aktivitas pertamamu.");

            kosong.setTextColor(Color.WHITE);
            kosong.setTextSize(15);
            kosong.setGravity(Gravity.CENTER);

            containerTugas.addView(kosong);

        } else {

            for (int i = 0; i < daftarTugas.size(); i++) {

                final int posisi = i;
                Task tugas = daftarTugas.get(i);

                LinearLayout baris = new LinearLayout(this);

                baris.setOrientation(LinearLayout.HORIZONTAL);
                baris.setGravity(Gravity.CENTER_VERTICAL);
                baris.setPadding(dp(8), dp(10), dp(8), dp(10));
                baris.setBackgroundResource(R.drawable.bg_task_card);

                LinearLayout.LayoutParams barisParams =
                        new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT);

                barisParams.bottomMargin = dp(10);
                baris.setLayoutParams(barisParams);

                CheckBox checkBox = new CheckBox(this);

                checkBox.setText(tugas.nama);
                checkBox.setTextSize(15);
                checkBox.setTextColor(
                        tugas.selesai ? Color.GRAY : Color.WHITE);
                checkBox.setChecked(tugas.selesai);

                checkBox.setButtonTintList(
                        android.content.res.ColorStateList.valueOf(
                                Color.parseColor("#60A5FA")));

                LinearLayout.LayoutParams checkParams =
                        new LinearLayout.LayoutParams(
                                0,
                                LinearLayout.LayoutParams.WRAP_CONTENT,
                                1);

                checkBox.setLayoutParams(checkParams);

                TextView menu = new TextView(this);

                menu.setText("⋮");
                menu.setTextSize(27);
                menu.setTextColor(
                        Color.parseColor("#60A5FA"));
                menu.setGravity(Gravity.CENTER);
                menu.setPadding(dp(14), dp(5), dp(14), dp(5));

                menu.setOnClickListener(v ->
                        tampilkanMenuTugas(posisi));

                checkBox.setOnCheckedChangeListener(
                        (button, checked) -> {

                            tugas.selesai = checked;

                            if (checked) {
                                batalkanAlarm(tugas);
                            }

                            saveTasks();
                            tampilkanDaftarTugas();
                        });

                baris.addView(checkBox);
                baris.addView(menu);

                containerTugas.addView(baris);

                if (tugas.alarmAt > System.currentTimeMillis()
                        && !tugas.selesai) {

                    TextView alarmInfo = new TextView(this);

                    SimpleDateFormat format =
                            new SimpleDateFormat(
                                    "dd MMM yyyy, HH:mm",
                                    Locale.getDefault());

                    alarmInfo.setText(
                            "  ⏰ Pengingat: " +
                                    format.format(tugas.alarmAt));

                    alarmInfo.setTextColor(
                            Color.parseColor("#60A5FA"));

                    alarmInfo.setTextSize(12);

                    LinearLayout.LayoutParams alarmParams =
                            new LinearLayout.LayoutParams(
                                    LinearLayout.LayoutParams.MATCH_PARENT,
                                    LinearLayout.LayoutParams.WRAP_CONTENT);

                    alarmParams.bottomMargin = dp(10);
                    alarmInfo.setLayoutParams(alarmParams);

                    containerTugas.addView(alarmInfo);
                }
            }
        }

        updateRingkasan();
    }

    // =====================================
    // RINGKASAN TUGAS
    // =====================================

    private void updateRingkasan() {

        int total = daftarTugas.size();
        int selesai = 0;

        for (Task tugas : daftarTugas) {
            if (tugas.selesai) {
                selesai++;
            }
        }

        tvTotalTugas.setText(String.valueOf(total));
        tvTugasSelesai.setText(String.valueOf(selesai));
        tvBelumSelesai.setText(
                String.valueOf(total - selesai));
    }

    // =====================================
    // MENYIMPAN DATA
    // =====================================

    private void saveTasks() {

        SharedPreferences prefs =
                getSharedPreferences(
                        "TaskFlowData",
                        MODE_PRIVATE);

        JSONArray array = new JSONArray();

        try {

            for (Task tugas : daftarTugas) {

                JSONObject object = new JSONObject();

                object.put("id", tugas.id);
                object.put("nama", tugas.nama);
                object.put("selesai", tugas.selesai);
                object.put("alarmAt", tugas.alarmAt);

                array.put(object);
            }

            prefs.edit()
                    .putString("daftar", array.toString())
                    .apply();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // =====================================
    // MEMUAT DATA
    // =====================================

    private void loadTasks() {

        SharedPreferences prefs =
                getSharedPreferences(
                        "TaskFlowData",
                        MODE_PRIVATE);

        String data = prefs.getString("daftar", "[]");

        daftarTugas.clear();

        try {

            JSONArray array = new JSONArray(data);

            for (int i = 0; i < array.length(); i++) {

                JSONObject object = array.getJSONObject(i);

                Task tugas = new Task(
                        object.getString("nama"));

                tugas.id = object.optString(
                        "id",
                        UUID.randomUUID().toString());

                tugas.selesai = object.optBoolean(
                        "selesai", false);

                tugas.alarmAt = object.optLong(
                        "alarmAt", 0);

                daftarTugas.add(tugas);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // =====================================
    // KONVERSI DP
    // =====================================

    private int dp(int value) {

        return (int) (value *
                getResources()
                        .getDisplayMetrics()
                        .density + 0.5f);
    }
}
