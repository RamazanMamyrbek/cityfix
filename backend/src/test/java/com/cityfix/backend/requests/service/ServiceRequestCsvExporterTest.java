package com.cityfix.backend.requests.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ServiceRequestCsvExporterTest {

    @Test
    void quotesCommasQuotesAndNewlinesPerRfc4180() {
        assertThat(ServiceRequestCsvExporter.csvCell("ул. Абая, 42")).isEqualTo("\"ул. Абая, 42\"");
        assertThat(ServiceRequestCsvExporter.csvCell("Фонарь \"Южный\"")).isEqualTo("\"Фонарь \"\"Южный\"\"\"");
        assertThat(ServiceRequestCsvExporter.csvCell("Обычный текст")).isEqualTo("Обычный текст");
        assertThat(ServiceRequestCsvExporter.csvCell(null)).isEmpty();
    }

    @Test
    void neutralizesSpreadsheetFormulaInjectionPrefixes() {
        assertThat(ServiceRequestCsvExporter.csvCell("=CMD|' /C calc'!A0")).startsWith("'=");
        assertThat(ServiceRequestCsvExporter.csvCell("+1+1")).isEqualTo("'+1+1");
        assertThat(ServiceRequestCsvExporter.csvCell("-2+3")).isEqualTo("'-2+3");
        assertThat(ServiceRequestCsvExporter.csvCell("@SUM(A1:A2)")).isEqualTo("'@SUM(A1:A2)");
    }
}
