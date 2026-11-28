package com.example.finance.report;

import com.example.finance.client.InternalServicesClient.GroupCount;
import com.example.finance.model.FinanceRecord;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Met en page le rapport financier mensuel au format PDF (bibliothèque OpenPDF).
 * Charte reprise des exports du frontend (bleu #1e3a8a).
 */
@Component
public class MonthlyReportPdfGenerator {

    private static final Locale FR = Locale.FRANCE;
    private static final Color PRIMARY = new Color(0x1e, 0x3a, 0x8a);
    private static final Color LIGHT = new Color(0xf1, 0xf5, 0xf9);
    private static final Color MUTED = new Color(0x64, 0x74, 0x8b);
    private static final Color GREEN = new Color(0x15, 0x80, 0x3d);
    private static final Color RED = new Color(0xb9, 0x1c, 0x1c);

    private static final DateTimeFormatter MOIS = DateTimeFormatter.ofPattern("MMMM yyyy", FR);
    private static final DateTimeFormatter JOUR = DateTimeFormatter.ofPattern("dd/MM/yyyy", FR);
    private static final DateTimeFormatter HORODATAGE = DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm", FR);

    private final Font title = font(18, Font.BOLD, Color.WHITE);
    private final Font subtitle = font(10, Font.NORMAL, Color.WHITE);
    private final Font h2 = font(12, Font.BOLD, PRIMARY);
    private final Font body = font(9, Font.NORMAL, Color.BLACK);
    private final Font bodyBold = font(9, Font.BOLD, Color.BLACK);
    private final Font small = font(8, Font.NORMAL, MUTED);
    private final Font th = font(9, Font.BOLD, Color.WHITE);

    public static String moisLabel(java.time.YearMonth periode) {
        String s = periode.format(MOIS);
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    /** « de novembre 2026 », mais « d'octobre 2026 », « d'avril 2026 », « d'août 2026 » (élision). */
    public static String deMois(java.time.YearMonth periode) {
        String s = periode.format(MOIS);
        return ("aeiouâéèêîôû".indexOf(s.charAt(0)) >= 0 ? "d'" : "de ") + s;
    }

    /** Montant au format « 1 250 000 FCFA » (espaces ordinaires : la police PDF standard n'a pas d'espace fine). */
    public static String fcfa(BigDecimal value) {
        NumberFormat nf = NumberFormat.getIntegerInstance(FR);
        nf.setMaximumFractionDigits(0);
        String formatted = nf.format(value == null ? BigDecimal.ZERO : value)
                .replace(' ', ' ')
                .replace(' ', ' ');
        return formatted + " FCFA";
    }

    public byte[] generate(MonthlyReportData data, LocalDateTime generatedAt) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 36, 36, 36, 48);
        PdfWriter writer = PdfWriter.getInstance(doc, out);
        writer.setPageEvent(new Footer(moisLabel(data.periode())));
        doc.addTitle("Rapport financier — " + moisLabel(data.periode()));
        doc.addAuthor("SDfinance");
        doc.open();

        addHeader(doc, data, generatedAt);
        addKpis(doc, data);

        section(doc, "Synthèse par groupe");
        addLignes(doc, data.parGroupe(), "Groupe");

        section(doc, "Synthèse par caisse");
        addLignes(doc, data.parCaisse(), "Caisse");

        section(doc, "Paiements des membres");
        addPaiements(doc, data.paiementsParType());

        section(doc, "Effectifs par groupe");
        addEffectifs(doc, data.effectifs());

        section(doc, "Détail des opérations du mois");
        addOperations(doc, data.operations());

        doc.close();
        return out.toByteArray();
    }

    // ------------------------------------------------------------------ sections

    private void addHeader(Document doc, MonthlyReportData data, LocalDateTime generatedAt) {
        PdfPTable band = new PdfPTable(1);
        band.setWidthPercentage(100);
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(PRIMARY);
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setPadding(14);
        cell.addElement(new Paragraph("SDfinance — Rapport financier mensuel", title));
        Paragraph p = new Paragraph(moisLabel(data.periode()), font(13, Font.BOLD, Color.WHITE));
        p.setSpacingBefore(2);
        cell.addElement(p);
        String arret = "Comptes arrêtés au " + data.arreteAu().format(JOUR)
                + "  ·  généré le " + generatedAt.format(HORODATAGE);
        cell.addElement(new Paragraph(arret, subtitle));
        band.addCell(cell);
        add(doc, band);
    }

    private void addKpis(Document doc, MonthlyReportData data) {
        PdfPTable kpis = new PdfPTable(4);
        kpis.setWidthPercentage(100);
        kpis.setSpacingBefore(12);
        kpis.addCell(kpi("Entrées", fcfa(data.totalEntrees()), GREEN));
        kpis.addCell(kpi("Sorties", fcfa(data.totalSorties()), RED));
        BigDecimal solde = data.solde();
        kpis.addCell(kpi("Solde du mois", fcfa(solde), solde.signum() < 0 ? RED : PRIMARY));
        kpis.addCell(kpi("Opérations", String.valueOf(data.nombreOperations()), PRIMARY));
        add(doc, kpis);
    }

    private PdfPCell kpi(String label, String value, Color color) {
        PdfPCell c = new PdfPCell();
        c.setBackgroundColor(LIGHT);
        c.setBorderColor(Color.WHITE);
        c.setBorderWidth(3);
        c.setPadding(8);
        c.addElement(new Paragraph(label, small));
        c.addElement(new Paragraph(value, font(12, Font.BOLD, color)));
        return c;
    }

    private void addLignes(Document doc, List<MonthlyReportData.Ligne> lignes, String colonne) {
        if (lignes.isEmpty()) {
            empty(doc, "Aucune opération enregistrée ce mois-ci.");
            return;
        }
        PdfPTable t = table(new float[]{4, 3, 3, 3}, colonne, "Entrées", "Sorties", "Solde");
        BigDecimal e = BigDecimal.ZERO, s = BigDecimal.ZERO;
        for (MonthlyReportData.Ligne l : lignes) {
            t.addCell(text(l.libelle(), body));
            t.addCell(amount(l.entrees(), body));
            t.addCell(amount(l.sorties(), body));
            t.addCell(amount(l.solde(), body));
            e = e.add(l.entrees());
            s = s.add(l.sorties());
        }
        t.addCell(total("Total"));
        t.addCell(totalAmount(e));
        t.addCell(totalAmount(s));
        t.addCell(totalAmount(e.subtract(s)));
        add(doc, t);
    }

    private void addPaiements(Document doc, List<MonthlyReportData.LignePaiement> paiements) {
        if (paiements.isEmpty()) {
            empty(doc, "Aucun paiement de membre ce mois-ci.");
            return;
        }
        PdfPTable t = table(new float[]{5, 2, 4}, "Type", "Nombre", "Montant");
        int n = 0;
        BigDecimal total = BigDecimal.ZERO;
        for (MonthlyReportData.LignePaiement p : paiements) {
            t.addCell(text(p.type(), body));
            t.addCell(number(p.nombre(), body));
            t.addCell(amount(p.total(), body));
            n += p.nombre();
            total = total.add(p.total());
        }
        t.addCell(total("Total"));
        t.addCell(number(n, bodyBold));
        t.addCell(totalAmount(total));
        add(doc, t);
    }

    private void addEffectifs(Document doc, List<GroupCount> effectifs) {
        if (effectifs == null) {
            empty(doc, "Effectifs indisponibles : le service des membres n'a pas répondu lors de la génération.");
            return;
        }
        if (effectifs.isEmpty()) {
            empty(doc, "Aucun membre enregistré.");
            return;
        }
        PdfPTable t = table(new float[]{6, 3}, "Groupe", "Membres");
        long total = 0;
        for (GroupCount g : effectifs) {
            long nb = g.nombreMembres() == null ? 0 : g.nombreMembres();
            t.addCell(text(FinanceLabels.groupe(g.groupeId()), body));
            t.addCell(number(nb, body));
            total += nb;
        }
        t.addCell(total("Total"));
        t.addCell(number(total, bodyBold));
        add(doc, t);
    }

    private void addOperations(Document doc, List<FinanceRecord> operations) {
        if (operations.isEmpty()) {
            empty(doc, "Aucune opération enregistrée ce mois-ci.");
            return;
        }
        PdfPTable t = table(new float[]{2.2f, 2.8f, 3.2f, 2f, 3.5f, 3f}, "Date", "Type", "Caisse", "Groupe", "Membre / libellé", "Montant");
        t.setHeaderRows(1); // en-tête répété sur chaque page
        for (FinanceRecord r : operations) {
            boolean sortie = MonthlyReportData.isSortie(r);
            t.addCell(text(r.getDateOperation().format(JOUR), body));
            t.addCell(text(FinanceLabels.typeOperation(r), body));
            t.addCell(text(FinanceLabels.caisse(r.getCaisseId()), body));
            t.addCell(text(FinanceLabels.groupe(r.getGroupeId()), body));
            t.addCell(text(libelle(r), body));
            BigDecimal m = r.getMontant() == null ? BigDecimal.ZERO : r.getMontant();
            t.addCell(amount(sortie ? m.negate() : m, font(9, Font.NORMAL, sortie ? RED : Color.BLACK)));
        }
        add(doc, t);
    }

    private static String libelle(FinanceRecord r) {
        if (r.getMembreNom() != null && !r.getMembreNom().isBlank()) {
            return r.getMembreNom();
        }
        if (r.getTypeRecord() == FinanceRecord.RecordType.PAIEMENT_MEMBRE) {
            return FinanceLabels.typePaiement(r.getDescription());
        }
        if (r.getMotif() != null && !r.getMotif().isBlank()) {
            // FACTURES -> « Factures », TRANSPORT_DES_MEMBRES -> « Transport des membres »
            String m = r.getMotif().replace('_', ' ').toLowerCase(FR);
            return Character.toUpperCase(m.charAt(0)) + m.substring(1);
        }
        return r.getDescription() == null ? "" : r.getDescription();
    }

    // ------------------------------------------------------------------ helpers

    private void section(Document doc, String titre) {
        Paragraph p = new Paragraph(titre, h2);
        p.setSpacingBefore(16);
        p.setSpacingAfter(6);
        add(doc, p);
    }

    private void empty(Document doc, String message) {
        add(doc, new Paragraph(message, font(9, Font.ITALIC, MUTED)));
    }

    private PdfPTable table(float[] widths, String... headers) {
        PdfPTable t = new PdfPTable(widths);
        t.setWidthPercentage(100);
        for (String h : headers) {
            PdfPCell c = new PdfPCell(new Phrase(h, th));
            c.setBackgroundColor(PRIMARY);
            c.setBorderColor(PRIMARY);
            c.setPadding(5);
            t.addCell(c);
        }
        return t;
    }

    private PdfPCell text(String value, Font f) {
        PdfPCell c = new PdfPCell(new Phrase(value == null ? "" : value, f));
        c.setPadding(4);
        c.setBorderColor(new Color(0xcb, 0xd5, 0xe1));
        return c;
    }

    private PdfPCell amount(BigDecimal value, Font f) {
        PdfPCell c = text(fcfa(value), f);
        c.setHorizontalAlignment(Element.ALIGN_RIGHT);
        return c;
    }

    private PdfPCell number(long value, Font f) {
        PdfPCell c = text(String.valueOf(value), f);
        c.setHorizontalAlignment(Element.ALIGN_RIGHT);
        return c;
    }

    private PdfPCell total(String label) {
        PdfPCell c = text(label, bodyBold);
        c.setBackgroundColor(LIGHT);
        return c;
    }

    private PdfPCell totalAmount(BigDecimal value) {
        PdfPCell c = amount(value, bodyBold);
        c.setBackgroundColor(LIGHT);
        return c;
    }

    private static void add(Document doc, Element element) {
        try {
            doc.add(element);
        } catch (DocumentException e) {
            throw new IllegalStateException("Erreur de mise en page du rapport PDF", e);
        }
    }

    private static Font font(float size, int style, Color color) {
        return FontFactory.getFont(FontFactory.HELVETICA, BaseFont.CP1252, BaseFont.NOT_EMBEDDED, size, style, color);
    }

    /** Pied de page : titre du rapport et numéro de page. */
    private static final class Footer extends PdfPageEventHelper {
        private final String mois;
        private final Font f = font(8, Font.NORMAL, MUTED);

        Footer(String mois) {
            this.mois = mois;
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            Phrase phrase = new Phrase("SDfinance — Rapport financier " + mois + " — page " + writer.getPageNumber(), f);
            ColumnText.showTextAligned(writer.getDirectContent(), Element.ALIGN_CENTER, phrase,
                    (document.left() + document.right()) / 2, document.bottom() - 24, 0);
        }
    }
}
