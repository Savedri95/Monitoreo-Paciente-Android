package com.example.sistemademonitoreodepacientesencasa;

import androidx.appcompat.app.AppCompatActivity;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import org.json.JSONException;
import org.json.JSONObject;

// La ControlActivity debe implementar el Listener si llama a setMessageListener(this)
public class ControlActivity extends AppCompatActivity implements MqttManager.MessageListener {

    private static final String TAG = "ControlActivity";
    private MqttManager mqttManager;
    private final String PATIENT_ID = "joaquin";
    private final String CLIENT_ID = "ControlAndroid_" + PATIENT_ID;

    // Tópico de Monitoreo Único (Recomendado para el Dashboard Web)
    private final String TOPIC_MONITOREO_UNIFICADO = "pacientes/" + PATIENT_ID + "/monitoreo";
    // Tópicos individuales para comandos específicos si se desea (opcional)
    private final String TOPIC_BASE = "pacientes/" + PATIENT_ID;

    // Declaración de los elementos de UI para publicar
    private EditText etFrecuencia, etOxigeno;
    private Button btnActualizarFrecuencia, btnActualizarOxigeno, btnSimularCaida, btnResetearDetector;

    // Estado interno (para simular el envío de un JSON completo)
    private int currentHeartRate = 80;
    private int currentOxygen = 98;
    private boolean isFallDetected = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_control);

        // 1. Inicializar Componentes de UI
        try {
            etFrecuencia = findViewById(R.id.etHeartRate);
            etOxigeno = findViewById(R.id.etOxygen);
            btnActualizarFrecuencia = findViewById(R.id.btnUpdateHeart);
            btnActualizarOxigeno = findViewById(R.id.btnUpdateOxygen);
            btnSimularCaida = findViewById(R.id.btnSimulateFall);
            btnResetearDetector = findViewById(R.id.btnResetFall);

            // Valores iniciales en los campos de texto
            if (etFrecuencia != null) etFrecuencia.setText(String.valueOf(currentHeartRate));
            if (etOxigeno != null) etOxigeno.setText(String.valueOf(currentOxygen));


            // 2. Configurar Listeners de Clic
            if (btnActualizarFrecuencia != null) btnActualizarFrecuencia.setOnClickListener(v -> updateHeartRate());
            if (btnActualizarOxigeno != null) btnActualizarOxigeno.setOnClickListener(v -> updateOxygen());
            if (btnSimularCaida != null) btnSimularCaida.setOnClickListener(v -> updateFallStatus(true));
            if (btnResetearDetector != null) btnResetearDetector.setOnClickListener(v -> updateFallStatus(false));

        } catch (Exception e) {
            Log.e(TAG, "ERROR al encontrar IDs. Verifica activity_control.xml: " + e.getMessage());
        }

        // 3. Inicializar y Conectar MQTT
        // ⭐ CORRECCIÓN CRÍTICA: Se añade 'this' (Context) al constructor.
        mqttManager = new MqttManager(this, CLIENT_ID);

        mqttManager.setMessageListener(this);
        mqttManager.connect();
    }


    // LÓGICA DE ACTUALIZACIÓN DE DATOS Y PUBLICACIÓN UNIFICADA

    private void updateHeartRate() {
        if (etFrecuencia == null) return;
        String hrStr = etFrecuencia.getText().toString();
        if (hrStr.isEmpty()) {
            Toast.makeText(this, "Introduce un valor de Frecuencia", Toast.LENGTH_SHORT).show();
            return;
        }
        currentHeartRate = Integer.parseInt(hrStr);
        publishUnificado();
    }

    private void updateOxygen() {
        if (etOxigeno == null) return;
        String oxStr = etOxigeno.getText().toString();
        if (oxStr.isEmpty()) {
            Toast.makeText(this, "Introduce un valor de Oxígeno", Toast.LENGTH_SHORT).show();
            return;
        }
        currentOxygen = Integer.parseInt(oxStr);
        publishUnificado();
    }

    private void updateFallStatus(boolean detected) {
        isFallDetected = detected;
        publishUnificado();
        Toast.makeText(this, "Estado de Caída: " + (detected ? "DETECTADA" : "OK"), Toast.LENGTH_SHORT).show();
    }


    // ⭐⭐ MÉTODO CLAVE: Publicación Unificada en JSON para compatibilidad con el Dashboard Web
    private void publishUnificado() {
        try {
            JSONObject data = new JSONObject();
            data.put("heartRate", currentHeartRate);
            data.put("oxygen", currentOxygen);
            data.put("fall", isFallDetected);

            String payload = data.toString();

            if (mqttManager != null) {
                mqttManager.publish(TOPIC_MONITOREO_UNIFICADO, payload);
                Log.d(TAG, "JSON Enviado al Dashboard: " + payload);
                Toast.makeText(this, "Datos Unificados Enviados", Toast.LENGTH_SHORT).show();
            }
        } catch (JSONException e) {
            Log.e(TAG, "Error al crear JSON: " + e.getMessage());
        }
    }

    // MÉTODOS DE CALLBACK (Requeridos por la interfaz)

    @Override
    public void onMessageReceived(String topic, String payload) {
        // Control no necesita recibir mensajes, pero el método es requerido.
    }

    @Override
    public void onConnectionStatusChanged(boolean connected) {
        runOnUiThread(() -> {
            String status = connected ? "Control Conectado" : "Control Desconectado";
            Log.w(TAG, status);
            Toast.makeText(this, status, Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (mqttManager != null) {
            mqttManager.disconnect();
        }
    }
}