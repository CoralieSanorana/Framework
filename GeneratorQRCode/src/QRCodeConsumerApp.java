import com.rabbitmq.client.*;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class QRCodeConsumerApp {

    private static final String HOST = "localhost";
    private static final int PORT = 5672;
    private static final String USERNAME = "guest";
    private static final String PASSWORD = "guest";

    private static final String VIRTUAL_HOST = "hopital_instance";
    private static final String QUEUE_NAME = "patient_qrcode_queue";

    public static void main(String[] args) throws Exception {
        ConnectionFactory factory = new ConnectionFactory();
        factory.setHost(HOST);
        factory.setPort(PORT);
        factory.setUsername(USERNAME);
        factory.setPassword(PASSWORD);
        factory.setVirtualHost(VIRTUAL_HOST);

        // Ici, on garde la connexion ouverte en permanence pour ecouter la queue
        Connection connection = factory.newConnection();
        Channel channel = connection.createChannel();

        channel.queueDeclare(QUEUE_NAME, true, false, false, null);
        
        // Traiter un seul message a la fois
        channel.basicQos(1);

        System.out.println("[Consommateur] En attente de messages dans [" + VIRTUAL_HOST + " -> " + QUEUE_NAME + "]...");

        DeliverCallback deliverCallback = (consumerTag, delivery) -> {
            String message = new String(delivery.getBody(), StandardCharsets.UTF_8);
            System.out.println("[Consommateur] Message recu : '" + message + "'");

            try {
                // Verifie si le message correspond a "Patient id: [id] est cree"
                Pattern pattern = Pattern.compile("Patient id:\\s*(\\d+)\\s*est cree");
                Matcher matcher = pattern.matcher(message);

                if (matcher.find()) {
                    int patientId = Integer.parseInt(matcher.group(1));
                    System.out.println("[Consommateur] Declenchement generation QR Code pour Patient ID = " + patientId);

                    String response = PatientQrGenerator.genererQRCodePatient(patientId);
                    System.out.println("[Consommateur] QR Code genere : " + response);
                }

                // Confirme a RabbitMQ que le message a bien ete traite (suppression de la queue)
                channel.basicAck(delivery.getEnvelope().getDeliveryTag(), false);

            } catch (Exception e) {
                System.err.println("[Consommateur] Erreur de traitement : " + e.getMessage());
                // En cas d'erreur, on rejette le message et on le remet dans la queue (requeue = true)
                channel.basicNack(delivery.getEnvelope().getDeliveryTag(), false, true);
            }
        };

        // autoAck = false pour garantir qu'on ne perd aucun message en cas de crash
        channel.basicConsume(QUEUE_NAME, false, deliverCallback, consumerTag -> {});
    }
}
