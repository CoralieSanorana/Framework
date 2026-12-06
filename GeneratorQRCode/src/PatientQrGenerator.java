import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.EnumMap;
import java.util.Map;
import java.util.List;
import java.util.ArrayList;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.Enumeration;
import java.sql.Date;
import java.sql.Timestamp;

public class PatientQrGenerator {

    // URL de l'endpoint JSON expose par PatientController.findAll()
    private static final String API_PATIENTS_URL = "http://localhost:8085/Hopital_Framework/api/patients";
    
    // URL encodee dans chaque QR Code
    // private static final String QR_TARGET_BASE_URL = "http://172.16.1.221:8077/patients/";
    private static final int QR_PORT = 8077;
    private static final String QR_PATH_PREFIX = "/patients/";

    // Repertoire racine CDN (à adapter selon votre environnement : ex. "/user/local/cdn" ou "D:/cdn")
    private static final String CDN_ROOT = "D:/ITU/S5/Mr_Naina/Sprint_S5/QRCode";

    private static final int QR_WIDTH = 200;
    private static final int QR_HEIGHT = 200;

    public static void main(String[] args) {
        try {
            System.out.println("[QR] Recuperation des patients depuis : " + API_PATIENTS_URL);
            List<Patient> patients = recupererPatientsDepuisApi(API_PATIENTS_URL);
            System.out.println("[QR] " + patients.size() + " patient(s) trouve(s).");

            int generes = 0;
            int ignores = 0;

            for (Patient p : patients) {
                int id = p.getId();
                Path qrPath = construireCheminQrCode(id);

                // Ne genere que si le fichier n'existe pas encore
                if (Files.exists(qrPath)) {
                    ignores++;
                    System.out.println("[QR] Dejà existant pour patient #" + id + " -> " + qrPath);
                    continue;
                }

                String qrTargetBaseUrl = construireBaseUrlQr(args);
                String contenuQr = qrTargetBaseUrl + id;
                genererEtStockerQrCode(contenuQr, qrPath);
                generes++;
                System.out.println("[QR] Genere pour patient #" + id + " (" + contenuQr + ") -> " + qrPath);
            }

            System.out.println("[QR] Termine. Generes : " + generes + " | Dejà presents : " + ignores);

        } catch (Exception e) {
            System.err.println("[QR][ERREUR] " + e.getMessage());
            e.printStackTrace();
        }
    }

    public class Patient {
        private int id;
        private String matricule;
        private String nom;
        private String prenom;
        private Date date_naissance;
        private String sexe;
        private String telephone;
        private String groupeSanguin;
        private String situationMedicale;
        private Timestamp dateAdmission;

        public int getId() { return id; }
        public void setId(int id) { this.id = id; }
        public String getMatricule() { return matricule; }
        public void setMatricule(String matricule) { this.matricule = matricule; }
        public String getNom() { return nom; }
        public void setNom(String nom) { this.nom = nom; }
        public String getPrenom() { return prenom; }
        public void setPrenom(String prenom) { this.prenom = prenom; }
        public Date getDate_naissance() { return date_naissance; }
        public void setDate_naissance(Date date_naissance) { this.date_naissance = date_naissance; }
        public String getSexe() { return sexe; }
        public void setSexe(String sexe) { this.sexe = sexe; }
        public String getTelephone() { return telephone; }
        public void setTelephone(String telephone) { this.telephone = telephone; }
        public String getGroupeSanguin() { return groupeSanguin; }
        public void setGroupeSanguin(String groupeSanguin) { this.groupeSanguin = groupeSanguin; }
        public String getSituationMedicale() { return situationMedicale; }
        public void setSituationMedicale(String situationMedicale) { this.situationMedicale = situationMedicale; }
        public Timestamp getDateAdmission() { return dateAdmission; }
        public void setDateAdmission(Timestamp dateAdmission) { this.dateAdmission = dateAdmission; }
    }

    // Recupere et parse le JSON retourne par PatientController.findAll()
    public static List<Patient> recupererPatientsDepuisApi(String endpointUrl) throws IOException {
        URL url = new URL(endpointUrl.trim());
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setRequestProperty("Accept", "application/json");
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(10000);

        int status = conn.getResponseCode();
        if (status != HttpURLConnection.HTTP_OK) {
            StringBuilder errBuilder = new StringBuilder();
            if (conn.getErrorStream() != null) {
                try (BufferedReader errReader = new BufferedReader(
                        new InputStreamReader(conn.getErrorStream(), StandardCharsets.UTF_8))) {
                    String errLine;
                    while ((errLine = errReader.readLine()) != null) {
                        errBuilder.append(errLine);
                    }
                }
            }
            throw new IOException("echec appel API (" + status + ") sur " + endpointUrl + " | Reponse : " + errBuilder);
        }

        StringBuilder jsonBuilder = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                jsonBuilder.append(line);
            }
        } finally {
            conn.disconnect();
        }

        // Gson avec format de date/timestamp compatible SQL si necessaire
        Gson gson = new GsonBuilder()
                .setDateFormat("MMM dd, yyyy")
                .create();

        Type listType = new TypeToken<List<Patient>>() {}.getType();
        List<Patient> patients = gson.fromJson(jsonBuilder.toString(), listType);
        return patients != null ? patients : new ArrayList<>();
    }

    // Construit : <CDN_ROOT>/patients/<id_patient>/qrcode/<id_patient>-qrcode.jpg
    public static Path construireCheminQrCode(int patientId) {
        return Paths.get(
                CDN_ROOT,
                "patients",
                String.valueOf(patientId),
                "qrcode",
                patientId + "-qrcode.jpg"
        );
    }

    // Genere l'image JPG du QR Code et l'enregistre sur disque
    public static void genererEtStockerQrCode(String contenu, Path cibleJpg) throws WriterException, IOException {
        Path parentDir = cibleJpg.getParent();
        if (parentDir != null) {
            Files.createDirectories(parentDir);
        }

        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
        hints.put(EncodeHintType.MARGIN, 1);

        QRCodeWriter qrCodeWriter = new QRCodeWriter();
        BitMatrix bitMatrix = qrCodeWriter.encode(contenu, BarcodeFormat.QR_CODE, QR_WIDTH, QR_HEIGHT, hints);

        // ecrit directement en JPG
        MatrixToImageWriter.writeToPath(bitMatrix, "JPG", cibleJpg);
    }

    public static String detecterIpLocalePc() {
        String fallbackIp = "127.0.0.1";
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces != null && interfaces.hasMoreElements()) {
                NetworkInterface ni = interfaces.nextElement();

                // Ignore les interfaces eteintes, virtuelles/loopback ou sans adresse MAC
                if (!ni.isUp() || ni.isLoopback() || ni.isVirtual()) {
                    continue;
                }

                // evite souvent les cartes virtuelles Hyper-V / Docker / WSL si non prioritaires
                String displayName = ni.getDisplayName().toLowerCase();
                if (displayName.contains("vmware") || displayName.contains("virtualbox")
                        || displayName.contains("docker") || displayName.contains("wsl")
                        || displayName.contains("hyper-v")) {
                    continue;
                }

                Enumeration<InetAddress> addresses = ni.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress addr = addresses.nextElement();
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress() && addr.isSiteLocalAddress()) {
                        return addr.getHostAddress();
                    }
                }
            }
        } catch (SocketException e) {
            System.err.println("[QR][WARN] Impossible de detecter l'IP locale : " + e.getMessage());
        }
        return fallbackIp;
    }

    public static String construireBaseUrlQr(String[] args) {
        String ip = (args != null && args.length > 0 && args[0] != null && !args[0].trim().isEmpty())
                ? args[0].trim()
                : detecterIpLocalePc();
        return "http://" + ip + ":" + QR_PORT + QR_PATH_PREFIX;
    }

    public static String genererQRCodePatient(int id) {
        Path qrPath = construireCheminQrCode(id);
        if (Files.exists(qrPath)) {
            System.out.println("[QR] Deja existant pour patient #" + id + " -> " + qrPath);
            return qrPath.toString();
        }

        String qrTargetBaseUrl = construireBaseUrlQr(null);
        String contenuQr = qrTargetBaseUrl + id;
        try {
            genererEtStockerQrCode(contenuQr, qrPath);
            System.out.println("[QR] Genere pour patient #" + id + " (" + contenuQr + ") -> " + qrPath);
            return qrPath.toString();
        } catch (Exception e) {
            System.err.println("[QR][ERREUR] Echec generation QR Code pour patient #" + id + " : " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }
}