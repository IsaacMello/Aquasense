package com.aquasense.service;

import com.aquasense.config.FusoHorarioConfig;
import com.aquasense.model.Leitura;
import com.aquasense.repository.LeituraRepository;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class ExportacaoService {

    public static final int LIMITE_EXPORT = 5000;

    private static final DateTimeFormatter FMT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss").withZone(FusoHorarioConfig.BRASIL);

    private final LeituraRepository repository;

    public ExportacaoService(LeituraRepository repository) {
        this.repository = repository;
    }

    public String exportarCSV(long inicio, long fim, String nodeId) {
        List<Leitura> dados = buscar(inicio, fim, nodeId);
        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF'); // BOM para Excel abrir UTF-8
        sb.append("data_hora;no;temp_ar;umidade;temp_agua;ph;tds;turbidez;chuva;ts_unix\n");
        for (Leitura d : dados) {
            sb.append(csv(fmtTs(d.getTs()))).append(';')
                    .append(csv(d.getNodeId())).append(';')
                    .append(num(d.getAt())).append(';')
                    .append(num(d.getAh())).append(';')
                    .append(num(d.getWt())).append(';')
                    .append(num(d.getPh())).append(';')
                    .append(num(d.getTds())).append(';')
                    .append(num(d.getTu())).append(';')
                    .append(num(d.getRn())).append(';')
                    .append(d.getTs() != null ? d.getTs() : "").append('\n');
        }
        return sb.toString();
    }

    public byte[] exportarExcel(long inicio, long fim, String nodeId) {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Leituras");
            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);

            String[] cols = {
                    "Data/hora", "Nó", "Temp. ar (°C)", "Umidade (%)",
                    "Temp. água (°C)", "pH", "TDS (ppm)", "Turbidez", "Chuva", "ts Unix"
            };
            Row header = sheet.createRow(0);
            for (int i = 0; i < cols.length; i++) {
                var cell = header.createCell(i);
                cell.setCellValue(cols[i]);
                cell.setCellStyle(headerStyle);
            }

            List<Leitura> dados = buscar(inicio, fim, nodeId);
            int rowNum = 1;
            for (Leitura d : dados) {
                Row row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(fmtTs(d.getTs()));
                row.createCell(1).setCellValue(d.getNodeId() != null ? d.getNodeId() : "");
                setNum(row, 2, d.getAt());
                setNum(row, 3, d.getAh());
                setNum(row, 4, d.getWt());
                setNum(row, 5, d.getPh());
                setNum(row, 6, d.getTds());
                setNum(row, 7, d.getTu());
                setNum(row, 8, d.getRn());
                if (d.getTs() != null) {
                    row.createCell(9).setCellValue(d.getTs());
                } else {
                    row.createCell(9).setBlank();
                }
            }

            for (int i = 0; i < cols.length; i++) {
                sheet.autoSizeColumn(i);
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            workbook.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Erro ao gerar Excel", e);
        }
    }

    public long contar(long inicio, long fim, String nodeId) {
        return repository.contarParaExportacao(inicio, fim, normalizarNo(nodeId));
    }

    private List<Leitura> buscar(long inicio, long fim, String nodeId) {
        return repository.findParaExportacao(inicio, fim, normalizarNo(nodeId), LIMITE_EXPORT);
    }

    private static String normalizarNo(String nodeId) {
        if (nodeId == null || nodeId.isBlank()) {
            return null;
        }
        return nodeId.trim();
    }

    private static String fmtTs(Long ts) {
        if (ts == null || ts <= 0) {
            return "";
        }
        long epoch = ts > 10_000_000_000L ? ts / 1000 : ts;
        return FMT.format(Instant.ofEpochSecond(epoch));
    }

    private static String num(Double v) {
        return v == null ? "" : String.valueOf(v).replace('.', ',');
    }

    private static String csv(String v) {
        if (v == null) {
            return "";
        }
        if (v.contains(";") || v.contains("\"") || v.contains("\n")) {
            return '"' + v.replace("\"", "\"\"") + '"';
        }
        return v;
    }

    private void setNum(Row row, int col, Double value) {
        if (value != null) {
            row.createCell(col).setCellValue(value);
        } else {
            row.createCell(col).setBlank();
        }
    }

    /** Mantido para compatibilidade — últimas 50. */
    public String exportarCSV() {
        long fim = Instant.now().getEpochSecond();
        long inicio = fim - 7L * 24 * 3600;
        return exportarCSV(inicio, fim, null);
    }

    public byte[] exportarExcel() {
        long fim = Instant.now().getEpochSecond();
        long inicio = fim - 7L * 24 * 3600;
        return exportarExcel(inicio, fim, null);
    }

    public byte[] exportarCsvBytes(long inicio, long fim, String nodeId) {
        return exportarCSV(inicio, fim, nodeId).getBytes(StandardCharsets.UTF_8);
    }
}
