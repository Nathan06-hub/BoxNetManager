package service;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * Service dédié à la persistance binaire (Serializable) et à l'export de fichiers texte.
 */
public class PersistanceService {

    public void sauvegarderEtat(BoxInternetService service, File fichier) throws IOException {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(fichier))) {
            oos.writeObject(service);
        }
    }

    public BoxInternetService chargerEtat(File fichier) throws IOException, ClassNotFoundException {
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(fichier))) {
            Object obj = ois.readObject();
            if (obj instanceof BoxInternetService service) {
                return service;
            }
            throw new IOException("Fichier invalide : objet BoxInternetService attendu.");
        }
    }

    public void exporterTexte(String contenu, File fichier) throws IOException {
        Files.writeString(fichier.toPath(), contenu, StandardCharsets.UTF_8);
    }
}
