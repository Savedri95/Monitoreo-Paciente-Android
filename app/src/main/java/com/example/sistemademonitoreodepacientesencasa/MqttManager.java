package com.example.sistemademonitoreodepacientesencasa;

import android.content.Context;
import android.util.Log;
// Importaciones de Java para manejo de SSL
import java.security.KeyManagementException;
import java.security.NoSuchAlgorithmException;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.security.cert.X509Certificate;

// Importaciones de Paho específicas para Android Service
import org.eclipse.paho.android.service.MqttAndroidClient;
import org.eclipse.paho.client.mqttv3.IMqttActionListener;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.IMqttToken;
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;

public class MqttManager {

    private static final String TAG = "MqttManager";

    // Configuracion de HiveMQ Cloud (TLS/SSL)
    // Usamos el dominio que nos proporcionaste.
    private static final String BROKER_URI = "ssl://88179bef66384435aadfaed25b2965b8.s1.eu.hivemq.cloud:8883";
    private static final String USERNAME = "Savedri95";
    private static final String PASSWORD = "Pinguino456#";

    private MqttAndroidClient mqttClient;
    private MessageListener listener;

    public interface MessageListener {
        void onMessageReceived(String topic, String payload);
        void onConnectionStatusChanged(boolean connected);
    }

    public void setMessageListener(MessageListener listener) {
        this.listener = listener;
    }

    public MqttManager(Context context, String clientId) {
        mqttClient = new MqttAndroidClient(context.getApplicationContext(), BROKER_URI, clientId);
        mqttClient.setCallback(new SimpleMqttCallback());
    }

    public void connect() {
        if (mqttClient == null) {
            if (listener != null) listener.onConnectionStatusChanged(false);
            return;
        }

        MqttConnectOptions options = new MqttConnectOptions();
        options.setCleanSession(true);
        options.setUserName(USERNAME);
        options.setPassword(PASSWORD.toCharArray());
        options.setAutomaticReconnect(true);

        try {
            // ⭐ Intento de conexión normal
            mqttClient.connect(options, null, new MqttConnectionListener(options));
        } catch (MqttException e) {
            Log.e(TAG, "Excepción durante connect() inicial: " + e.getMessage());
            if (listener != null) listener.onConnectionStatusChanged(false);
        }
    }

    // ⭐ Implementación del Listener con manejo de reintento SSL
    private class MqttConnectionListener implements IMqttActionListener {
        private final MqttConnectOptions options;
        private boolean sslFallbackAttempted = false;

        public MqttConnectionListener(MqttConnectOptions options) {
            this.options = options;
        }

        @Override
        public void onSuccess(IMqttToken asyncActionToken) {
            Log.d(TAG, "Conexión exitosa a: " + BROKER_URI);
            if (listener != null) listener.onConnectionStatusChanged(true);
        }

        @Override
        public void onFailure(IMqttToken asyncActionToken, Throwable exception) {
            String reason = exception.getMessage() != null ? exception.getMessage() : "Error desconocido";
            Log.e(TAG, "Fallo al conectar al broker. Mensaje: " + reason);

            // Muestra el código de error para diagnóstico
            if (exception instanceof MqttException) {
                int code = ((MqttException) exception).getReasonCode();
                Log.e(TAG, "MqttException Code: " + code);

                // ⭐ Lógica de FALLBACK SSL si falla la conexión (Código 32103 o 0)
                // Intentamos forzar el uso de una fábrica de sockets SSL.
                if ((code == MqttException.REASON_CODE_CLIENT_EXCEPTION || code == 0) && !sslFallbackAttempted) {
                    Log.w(TAG, "SSL/Network error detectado. Intentando con SSLSocketFactory explícito.");
                    sslFallbackAttempted = true;
                    try {
                        options.setSocketFactory(getSslSocketFactory());
                        mqttClient.connect(options, null, this);
                        return; // Evita el listener.onConnectionStatusChanged(false) en el primer fallo.
                    } catch (MqttException | NoSuchAlgorithmException | KeyManagementException sslEx) {
                        Log.e(TAG, "Fallo en el fallback SSL: " + sslEx.getMessage());
                    }
                }
            }

            if (listener != null) listener.onConnectionStatusChanged(false);
        }
    }

    // ⭐ MÉTODO PARA GENERAR UN SSLSocketFactory BÁSICO (IGNORA VALIDACIÓN PARA LA PRUEBA)
    private SSLSocketFactory getSslSocketFactory() throws NoSuchAlgorithmException, KeyManagementException {
        // Creamos un TrustManager que confía en TODOS los certificados (solo para pruebas)
        TrustManager[] trustAllCerts = new TrustManager[]{
                new X509TrustManager() {
                    public X509Certificate[] getAcceptedIssuers() { return null; }
                    public void checkClientTrusted(X509Certificate[] certs, String authType) {}
                    public void checkServerTrusted(X509Certificate[] certs, String authType) {}
                }
        };

        // Inicializar el contexto SSL
        SSLContext sslContext = SSLContext.getInstance("TLS");
        sslContext.init(null, trustAllCerts, new java.security.SecureRandom());
        return sslContext.getSocketFactory();
    }

    // El resto de tus métodos (subscribe, publish, disconnect y SimpleMqttCallback) se mantienen iguales...

    public void subscribe(String topic) {
        try {
            if (mqttClient.isConnected()) {
                mqttClient.subscribe(topic, 1);
                Log.d(TAG, "Suscrito a: " + topic);
            }
        } catch (MqttException e) {
            Log.e(TAG, "Error al suscribirse: " + e.getMessage());
        }
    }

    public void publish(String topic, String payload) {
        if (mqttClient != null && mqttClient.isConnected()) {
            try {
                MqttMessage message = new MqttMessage(payload.getBytes());
                message.setQos(1);
                mqttClient.publish(topic, message);
                Log.d(TAG, "Publicado en [" + topic + "]: " + payload);
            } catch (MqttException e) {
                Log.e(TAG, "Error al publicar: " + e.getMessage());
            }
        } else {
            Log.e(TAG, "No se puede publicar, cliente no conectado.");
        }
    }

    public void disconnect() {
        try {
            if (mqttClient != null && mqttClient.isConnected()) {
                mqttClient.disconnect();
                Log.d(TAG, "Desconectado del broker.");
            }
        } catch (MqttException e) {
            Log.e(TAG, "Error al desconectar: " + e.getMessage());
        }
    }

    private class SimpleMqttCallback implements MqttCallbackExtended {

        @Override
        public void deliveryComplete(IMqttDeliveryToken token) {
        }

        @Override
        public void connectComplete(boolean reconnect, String serverURI) {
            Log.i(TAG, "Conexión completa. Reconnect: " + reconnect);
            if (reconnect) {
                if (listener != null) listener.onConnectionStatusChanged(true);
            }
        }

        @Override
        public void connectionLost(Throwable cause) {
            Log.e(TAG, "Conexión perdida: " + cause.getMessage());
            if (listener != null) {
                listener.onConnectionStatusChanged(false);
            }
        }

        @Override
        public void messageArrived(String topic, MqttMessage message) throws Exception {
            final String payload = new String(message.getPayload());
            Log.d(TAG, "Mensaje recibido en [" + topic + "]: " + payload);
            if (listener != null) {
                listener.onMessageReceived(topic, payload);
            }
        }
    }
}