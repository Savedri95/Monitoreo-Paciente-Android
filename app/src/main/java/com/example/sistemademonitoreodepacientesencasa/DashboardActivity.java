package com.example.sistemademonitoreodepacientesencasa;

import android.os.Bundle;
import android.util.Log;
import androidx.appcompat.app.AppCompatActivity;

// La Activity debe implementar el oyente de MqttManager para recibir actualizaciones
public class DashboardActivity extends AppCompatActivity implements MqttManager.MessageListener {

    private MqttManager mqttManager;
    private static final String TAG = "DashboardActivity";

    // Tópico para recibir los datos (Comodín para recibir todos los datos del paciente)
    private static final String TOPIC_SUSCRIPCION = "pacientes/joaquin/#";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Asegúrate de que este setContentView apunte a tu layout del Dashboard
        // setContentView(R.layout.activity_dashboard);

        // 1. Inicializa MqttManager
        // Genera un ClientId único
        String clientId = "AndroidDashboard_" + System.currentTimeMillis();

        // ⭐ CORRECCIÓN CRÍTICA: Se añade 'this' (Context) al constructor.
        mqttManager = new MqttManager(this, clientId);

        // 2. Establece la Activity como oyente
        mqttManager.setMessageListener(this);

        // 3. Intenta Conectar
        mqttManager.connect();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // 4. Desconectar al destruir la Activity para liberar recursos
        if (mqttManager != null) {
            mqttManager.disconnect();
        }
    }

    // --- Implementación de MqttManager.MessageListener ---

    // Se llama cuando llega un mensaje MQTT
    @Override
    public void onMessageReceived(String topic, String payload) {
        // Ejecutar en el hilo principal de la UI para actualizar vistas
        runOnUiThread(() -> {
            Log.i(TAG, "DATOS RECIBIDOS en [" + topic + "]: " + payload);
            // Aquí debes parsear el payload (que será JSON o valor simple) y actualizar tu UI
            // Nota: La lógica de actualización de la UI del Dashboard Android debe ir aquí.
        });
    }

    // Se llama cuando el estado de la conexión cambia
    @Override
    public void onConnectionStatusChanged(boolean connected) {
        // Ejecutar en el hilo principal de la UI para actualizar vistas
        runOnUiThread(() -> {
            String status = connected ? "✅ Conectado a HiveMQ" : "❌ Desconectado";
            Log.w(TAG, "Estado de Conexión: " + status);

            // Si la conexión es exitosa, suscríbete al tópico de datos
            if (connected) {
                mqttManager.subscribe(TOPIC_SUSCRIPCION);
            }
        });
    }
}