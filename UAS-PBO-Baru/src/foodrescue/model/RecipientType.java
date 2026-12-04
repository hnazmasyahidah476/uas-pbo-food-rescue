package foodrescue.model;

public enum RecipientType {
    ORPHANAGE("Panti Asuhan"),
    COMMUNITY("Komunitas Sosial"),
    INDIVIDUAL("Individu Membutuhkan");

    private final String label;

    RecipientType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
