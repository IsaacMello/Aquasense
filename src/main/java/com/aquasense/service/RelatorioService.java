package com.aquasense.service;

import com.aquasense.config.FusoHorarioConfig;
import com.aquasense.model.Leitura;
import com.aquasense.repository.LeituraRepository;
import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Gera o PDF do relatório de monitoramento.
 */
@Service
public class RelatorioService {

    private static final Color TEAL = new Color(46, 196, 182);
    private static final Color NAVY = new Color(10, 31, 42);
    private static final Color MUTED = new Color(90, 110, 120);
    private static final int LIMITE_LEITURAS = 40;
    private static final int LIMITE_ALERTAS = 25;

    private static final DateTimeFormatter FMT_LONGO =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(FusoHorarioConfig.BRASIL);
    private static final DateTimeFormatter FMT_CURTO =
            DateTimeFormatter.ofPattern("dd/MM HH:mm").withZone(FusoHorarioConfig.BRASIL);

    private final LeituraRepository leituraRepository;

    public RelatorioService(LeituraRepository leituraRepository) {
        this.leituraRepository = leituraRepository;
    }

    public byte[] gerarPdf() {
        long fim = Instant.now().getEpochSecond();
        long inicio = LocalDateTime.now(FusoHorarioConfig.BRASIL)
                .toLocalDate()
                .atStartOfDay(FusoHorarioConfig.BRASIL)
                .toEpochSecond();
        return gerarPdf(inicio, fim, null, "Todos os tanques");
    }

    public byte[] gerarPdf(long inicio, long fim, String nodeId, String rotuloTanque) {
        try {
            Document document = new Document(PageSize.A4, 42, 42, 48, 48);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            PdfWriter.getInstance(document, out);
            document.open();

            String no = blankToNull(nodeId);

            PdfPTable header = new PdfPTable(2);
            header.setWidthPercentage(100);
            header.setWidths(new float[]{1.2f, 3.5f});

            PdfPCell logoCell = new PdfPCell();
            logoCell.setBorder(Rectangle.NO_BORDER);
            logoCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            try {
                ClassPathResource logoRes = new ClassPathResource("static/icons/icon-192.png");
                Image logo = Image.getInstance(logoRes.getURL());
                logo.scaleToFit(64, 64);
                logoCell.addElement(logo);
            } catch (Exception e) {
                Paragraph fallback = new Paragraph("AquaSense",
                        new Font(Font.HELVETICA, 14, Font.BOLD, TEAL));
                logoCell.addElement(fallback);
            }
            header.addCell(logoCell);

            PdfPCell titleCell = new PdfPCell();
            titleCell.setBorder(Rectangle.NO_BORDER);
            titleCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            titleCell.addElement(new Paragraph("AquaSense",
                    new Font(Font.HELVETICA, 20, Font.BOLD, NAVY)));
            titleCell.addElement(new Paragraph(
                    "Monitoramento de piscicultura utilizando elementos de IoT",
                    new Font(Font.HELVETICA, 11, Font.NORMAL, MUTED)));
            titleCell.addElement(new Paragraph(
                    "Gerado em " + LocalDateTime.now(FusoHorarioConfig.BRASIL)
                            .format(DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm")),
                    new Font(Font.HELVETICA, 9, Font.NORMAL, MUTED)));
            header.addCell(titleCell);
            document.add(header);

            PdfPTable linha = new PdfPTable(1);
            linha.setWidthPercentage(100);
            linha.setSpacingBefore(10);
            linha.setSpacingAfter(16);
            PdfPCell bar = new PdfPCell();
            bar.setFixedHeight(3f);
            bar.setBackgroundColor(TEAL);
            bar.setBorder(Rectangle.NO_BORDER);
            linha.addCell(bar);
            document.add(linha);

            document.add(secao("Período e escopo"));
            document.add(paragrafo("De: " + FMT_LONGO.format(Instant.ofEpochSecond(inicio))));
            document.add(paragrafo("Até: " + FMT_LONGO.format(Instant.ofEpochSecond(fim))));
            document.add(paragrafo("Tanque / nó: " +
                    (rotuloTanque != null && !rotuloTanque.isBlank() ? rotuloTanque : "Todos")));
            long total = leituraRepository.contarParaExportacao(inicio, fim, no);
            document.add(paragrafo("Leituras no período: " + total));
            document.add(Chunk.NEWLINE);

            Double mediaWt = no == null
                    ? leituraRepository.mediaWtEntre(inicio, fim + 1)
                    : leituraRepository.mediaWtEntrePorNo(no, inicio, fim + 1);
            Double mediaPh = leituraRepository.mediaPhEntre(inicio, fim + 1, no);
            Double mediaTds = leituraRepository.mediaTdsEntre(inicio, fim + 1, no);

            document.add(secao("Resumo do período"));
            document.add(paragrafo("Média temp. água: " +
                    (mediaWt != null ? String.format("%.2f °C", mediaWt) : "sem dados")));
            document.add(paragrafo("Média pH: " +
                    (mediaPh != null ? String.format("%.2f", mediaPh) : "sem dados")));
            document.add(paragrafo("Média TDS: " +
                    (mediaTds != null ? String.format("%.0f ppm", mediaTds) : "sem dados")));
            document.add(Chunk.NEWLINE);

            List<Leitura> leituras = leituraRepository.findParaExportacao(
                    inicio, fim, no, LIMITE_LEITURAS);
            document.add(secao("Leituras recentes do período"));
            if (leituras.isEmpty()) {
                document.add(paragrafo("Nenhuma leitura neste intervalo."));
            } else {
                if (total > LIMITE_LEITURAS) {
                    document.add(paragrafo(
                            "Mostrando as " + LIMITE_LEITURAS + " mais recentes (de " + total + ")."));
                }
                document.add(tabelaLeituras(leituras));
            }
            document.add(Chunk.NEWLINE);

            List<Leitura> alertas = leituraRepository.findAlertCandidatesFiltrado(
                    inicio, fim, no, LIMITE_ALERTAS);
            document.add(secao("Ocorrências fora da faixa"));
            if (alertas.isEmpty()) {
                document.add(paragrafo("Nenhuma ocorrência fora da faixa neste período."));
            } else {
                document.add(tabelaOcorrencias(alertas));
            }

            document.add(Chunk.NEWLINE);
            Paragraph rodape = new Paragraph(
                    "AquaSense · monitoramento de piscicultura com IoT · relatório a partir das leituras.",
                    new Font(Font.HELVETICA, 8, Font.ITALIC, MUTED));
            rodape.setAlignment(Element.ALIGN_CENTER);
            document.add(rodape);

            document.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Erro ao gerar PDF: " + e.getMessage(), e);
        }
    }

    private Paragraph secao(String texto) {
        Paragraph p = new Paragraph(texto, new Font(Font.HELVETICA, 13, Font.BOLD, NAVY));
        p.setSpacingBefore(6);
        p.setSpacingAfter(8);
        return p;
    }

    private Paragraph paragrafo(String texto) {
        return new Paragraph(texto, new Font(Font.HELVETICA, 10, Font.NORMAL, Color.DARK_GRAY));
    }

    private PdfPTable tabelaLeituras(List<Leitura> dados) throws DocumentException {
        PdfPTable table = new PdfPTable(6);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{1.8f, 0.9f, 1.1f, 0.9f, 1.0f, 1.0f});
        cabecalho(table, "Quando", "Nó", "Temp. água", "pH", "TDS", "Turbidez");

        Font corpo = new Font(Font.HELVETICA, 8, Font.NORMAL, Color.DARK_GRAY);
        for (Leitura d : dados) {
            table.addCell(celula(fmtCurto(d.getTs()), corpo));
            table.addCell(celula(d.getNodeId(), corpo));
            table.addCell(celula(fmt(d.getWt()), corpo));
            table.addCell(celula(fmt(d.getPh()), corpo));
            table.addCell(celula(fmt(d.getTds()), corpo));
            table.addCell(celula(fmt(d.getTu()), corpo));
        }
        return table;
    }

    private PdfPTable tabelaOcorrencias(List<Leitura> dados) throws DocumentException {
        PdfPTable table = new PdfPTable(4);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{1.8f, 0.9f, 1.4f, 2.4f});
        cabecalho(table, "Quando", "Nó", "Tipo", "Detalhe");
        Font corpo = new Font(Font.HELVETICA, 8, Font.NORMAL, Color.DARK_GRAY);
        for (Leitura d : dados) {
            String[] occ = classificar(d);
            table.addCell(celula(fmtCurto(d.getTs()), corpo));
            table.addCell(celula(d.getNodeId(), corpo));
            table.addCell(celula(occ[0], corpo));
            table.addCell(celula(occ[1], corpo));
        }
        return table;
    }

    private String[] classificar(Leitura d) {
        if (d.getRn() != null && d.getRn() < 500) {
            return new String[]{"Chuva", "Sensor rn=" + fmt(d.getRn())};
        }
        if (d.getPh() != null && (d.getPh() < 6.5 || d.getPh() > 8.5)) {
            return new String[]{"pH", "pH=" + fmt(d.getPh())};
        }
        if (d.getWt() != null && (d.getWt() > 32 || d.getWt() < 22)) {
            return new String[]{"Temperatura", "wt=" + fmt(d.getWt()) + " °C"};
        }
        if (d.getTu() != null && d.getTu() > 50) {
            return new String[]{"Turbidez", "tu=" + fmt(d.getTu())};
        }
        if (d.getTds() != null && d.getTds() > AlertaService.TDS_LIMITE) {
            return new String[]{"TDS", "tds=" + fmt(d.getTds())};
        }
        return new String[]{"Fora da faixa", "-"};
    }

    private void cabecalho(PdfPTable table, String... cols) {
        Font font = new Font(Font.HELVETICA, 8, Font.BOLD, Color.WHITE);
        for (String c : cols) {
            PdfPCell cell = new PdfPCell(new Phrase(c, font));
            cell.setBackgroundColor(NAVY);
            cell.setPadding(6);
            cell.setBorder(Rectangle.NO_BORDER);
            table.addCell(cell);
        }
    }

    private PdfPCell celula(String texto, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(texto != null ? texto : "-", font));
        cell.setPadding(5);
        cell.setBorderColor(new Color(220, 228, 232));
        return cell;
    }

    private String fmt(Double v) {
        return v == null ? "-" : String.format("%.2f", v);
    }

    private String fmtCurto(Long ts) {
        if (ts == null || ts <= 0) {
            return "-";
        }
        long epoch = ts > 10_000_000_000L ? ts / 1000 : ts;
        return FMT_CURTO.format(Instant.ofEpochSecond(epoch));
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
