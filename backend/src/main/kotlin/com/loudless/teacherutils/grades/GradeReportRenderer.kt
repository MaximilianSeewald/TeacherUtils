package com.loudless.teacherutils.grades

object GradeReportRenderer {
    fun render(report: GradeReport): String = buildString {
        appendLine("<!doctype html>")
        appendLine("<html lang=\"de\">")
        appendLine("<head>")
        appendLine("  <meta charset=\"UTF-8\">")
        appendLine("  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">")
        appendLine("  <title>Notenübersicht</title>")
        appendLine("  <style>")
        appendLine(createStyles())
        appendLine("  </style>")
        appendLine("</head>")
        appendLine("<body>")
        appendLine("  <main class=\"sheet\">")
        appendLine("    <header class=\"sheet-header\">")
        appendLine("      <div class=\"field\"><span>Fach</span><strong></strong></div>")
        appendLine("      <div class=\"field\"><span>Datum</span><strong></strong></div>")
        appendLine("      <div class=\"field\"><span>Klasse</span><strong></strong></div>")
        appendLine("      <div class=\"field field-wide\"><span>Thema</span><strong></strong></div>")
        appendLine("    </header>")
        appendLine("    <section class=\"content-grid\">")
        appendLine("      <section class=\"points-panel\" aria-labelledby=\"points-title\">")
        appendLine("        <div class=\"section-heading\">")
        appendLine("          <p>Auswertung</p>")
        appendLine("          <h1 id=\"points-title\">Punkteübersicht</h1>")
        appendLine("        </div>")
        appendLine("        <div class=\"point-list\">")
        report.pointRows.forEach { row ->
            appendLine("          <div class=\"point-row grade-${row.grade}\">")
            appendLine("            <div class=\"grade-badge\">${row.gradeMarker}</div>")
            appendLine("            <div class=\"point-value\">${escapeHtml(row.points)}</div>")
            appendLine("            <div class=\"student-list\">${formatStudents(row.students)}</div>")
            appendLine("          </div>")
        }
        appendLine("        </div>")
        appendLine("      </section>")
        appendLine("      <aside class=\"summary-panel\">")
        appendLine("        <section class=\"distribution\" aria-labelledby=\"distribution-title\">")
        appendLine("          <p class=\"eyebrow\">Notenspiegel</p>")
        appendLine("          <h2 id=\"distribution-title\">Klassenübersicht</h2>")
        appendLine("          <div class=\"distribution-grid\">")
        (1..6).forEach { grade ->
            appendLine("            <div class=\"distribution-cell grade-${grade}\">")
            appendLine("              <span>Note $grade</span>")
            appendLine("              <strong>${report.distribution.counts[grade - 1]}</strong>")
            appendLine("            </div>")
        }
        appendLine("            <div class=\"distribution-cell average\">")
        appendLine("              <span>Ø</span>")
        appendLine("              <strong>${escapeHtml(report.distribution.average)}</strong>")
        appendLine("            </div>")
        appendLine("          </div>")
        appendLine("        </section>")
        appendLine("        <section class=\"scale\" aria-labelledby=\"scale-title\">")
        appendLine("          <p class=\"eyebrow\">Bewertung</p>")
        appendLine("          <h2 id=\"scale-title\">Notenschlüssel</h2>")
        appendLine("          <table>")
        appendLine("            <thead><tr><th>Note</th><th>Punkte</th><th>Prozent</th></tr></thead>")
        appendLine("            <tbody>")
        report.scaleRows.forEach { row ->
            appendLine("              <tr class=\"grade-${row.grade}\"><td>${row.grade}</td><td>${escapeHtml(row.points)}</td><td>${escapeHtml(row.percentage)}</td></tr>")
        }
        appendLine("            </tbody>")
        appendLine("          </table>")
        appendLine("        </section>")
        appendLine("        <section class=\"differentiated\" aria-labelledby=\"differentiated-title\">")
        appendLine("          <p class=\"eyebrow\">Differenziert</p>")
        appendLine("          <h2 id=\"differentiated-title\">Zusatzfeld</h2>")
        appendLine("          <div class=\"empty-notes\"></div>")
        appendLine("        </section>")
        appendLine("      </aside>")
        appendLine("    </section>")
        appendLine("  </main>")
        appendLine("</body>")
        appendLine("</html>")
    }

    private fun formatStudents(students: List<String>): String =
        if (students.isEmpty()) {
            "<span class=\"empty-slot\"></span>"
        } else {
            students.joinToString("") { "<span>${escapeHtml(it)}</span>" }
        }

    private fun escapeHtml(value: String): String =
        value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")

    private fun createStyles(): String = """
        :root {
          color-scheme: light;
          --ink: #1d2433;
          --muted: #667085;
          --line: #d8dee9;
          --paper: #fffdf8;
          --page: #f3f6fb;
          --green: #24c55e;
          --lime: #d5ef67;
          --amber: #ffd166;
          --orange: #f7a268;
          --rose: #f27a8a;
          --red: #e9576a;
        }

        * { box-sizing: border-box; }

        body {
          margin: 0;
          min-height: 100vh;
          color: var(--ink);
          background:
            linear-gradient(135deg, rgba(36, 197, 94, .12), transparent 34%),
            linear-gradient(315deg, rgba(233, 87, 106, .12), transparent 38%),
            var(--page);
          font-family: Inter, ui-sans-serif, system-ui, -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif;
          padding: 32px;
        }

        .sheet {
          width: min(1180px, 100%);
          margin: 0 auto;
          background: var(--paper);
          border: 1px solid #e6e0d2;
          box-shadow: 0 24px 70px rgba(42, 50, 66, .16);
          padding: 28px;
        }

        .sheet-header {
          display: grid;
          grid-template-columns: 1fr 1fr .7fr 2fr;
          gap: 14px;
          margin-bottom: 26px;
        }

        .field {
          min-height: 72px;
          border: 2px solid var(--line);
          background: #fff;
          padding: 12px 14px;
        }

        .field span,
        .eyebrow,
        .section-heading p {
          color: var(--muted);
          font-size: 12px;
          font-weight: 800;
          letter-spacing: .08em;
          text-transform: uppercase;
        }

        .field strong {
          display: block;
          min-height: 24px;
          margin-top: 10px;
          border-bottom: 2px solid #f0d0d8;
        }

        .content-grid {
          display: grid;
          grid-template-columns: minmax(0, 1.25fr) minmax(360px, .75fr);
          gap: 28px;
          align-items: start;
        }

        h1,
        h2,
        p {
          margin: 0;
        }

        h1 {
          font-size: 30px;
          line-height: 1.1;
        }

        h2 {
          font-size: 21px;
          line-height: 1.2;
          margin-top: 4px;
        }

        .points-panel,
        .summary-panel {
          min-width: 0;
        }

        .point-list {
          margin-top: 18px;
          border: 1px solid var(--line);
          background: #fff;
        }

        .point-row {
          display: grid;
          grid-template-columns: 50px 76px minmax(0, 1fr);
          min-height: 40px;
          border-bottom: 1px solid #edf0f5;
        }

        .point-row:last-child {
          border-bottom: 0;
        }

        .grade-badge,
        .point-value {
          display: flex;
          align-items: center;
          justify-content: center;
          font-weight: 800;
          border-right: 1px solid var(--line);
        }

        .grade-badge {
          color: #fff;
          font-size: 18px;
        }

        .point-value {
          background: #fbfcff;
          color: #344054;
          font-variant-numeric: tabular-nums;
        }

        .student-list {
          display: flex;
          align-items: center;
          flex-wrap: wrap;
          gap: 8px;
          min-width: 0;
          padding: 7px 10px;
        }

        .student-list span:not(.empty-slot) {
          max-width: 100%;
          overflow-wrap: anywhere;
          border: 1px solid #dfe5ef;
          background: #fff;
          padding: 4px 9px;
          font-size: 13px;
          font-weight: 700;
        }

        .empty-slot {
          min-height: 1px;
        }

        .grade-1 .grade-badge { background: var(--green); }
        .grade-2 .grade-badge { background: #bfdc4f; color: #253111; }
        .grade-3 .grade-badge { background: var(--amber); color: #4c3600; }
        .grade-4 .grade-badge { background: var(--orange); color: #4d2200; }
        .grade-5 .grade-badge { background: var(--rose); }
        .grade-6 .grade-badge { background: var(--red); }

        .summary-panel {
          display: grid;
          gap: 22px;
        }

        .distribution,
        .scale,
        .differentiated {
          border: 1px solid var(--line);
          background: #fff;
          padding: 20px;
        }

        .empty-notes {
          min-height: 190px;
          margin-top: 18px;
          border: 2px dashed #d8dee9;
          background:
            repeating-linear-gradient(
              to bottom,
              #fff 0,
              #fff 31px,
              #edf0f5 32px
            );
        }

        .distribution-grid {
          display: grid;
          grid-template-columns: repeat(7, minmax(0, 1fr));
          margin-top: 18px;
          border: 1px solid var(--line);
        }

        .distribution-cell {
          min-height: 92px;
          display: flex;
          flex-direction: column;
          align-items: center;
          justify-content: center;
          border-right: 1px solid var(--line);
          gap: 8px;
        }

        .distribution-cell:last-child {
          border-right: 0;
        }

        .distribution-cell span {
          color: var(--muted);
          font-size: 11px;
          font-weight: 800;
          text-transform: uppercase;
        }

        .distribution-cell strong {
          font-size: 34px;
          line-height: 1;
          font-variant-numeric: tabular-nums;
        }

        .distribution-cell.average {
          background: #f8fafc;
        }

        table {
          width: 100%;
          margin-top: 18px;
          border-collapse: collapse;
          font-variant-numeric: tabular-nums;
        }

        th,
        td {
          padding: 13px 14px;
          border-bottom: 1px solid var(--line);
          text-align: left;
        }

        th {
          color: var(--muted);
          font-size: 12px;
          letter-spacing: .08em;
          text-transform: uppercase;
        }

        td:first-child {
          width: 72px;
          font-weight: 900;
        }

        tbody tr:last-child td {
          border-bottom: 0;
        }

        @media print {
          body {
            background: #fff;
            padding: 0;
          }

          .sheet {
            width: 100%;
            box-shadow: none;
            border: 0;
          }
        }

        @media (max-width: 900px) {
          body {
            padding: 14px;
          }

          .sheet {
            padding: 16px;
          }

          .sheet-header,
          .content-grid {
            grid-template-columns: 1fr;
          }

          .distribution-grid {
            grid-template-columns: repeat(2, minmax(0, 1fr));
          }

          .distribution-cell {
            border-bottom: 1px solid var(--line);
          }
        }
    """.trimIndent()
}

data class GradeReport(
    val pointRows: List<PointRow>,
    val distribution: GradeDistribution,
    val scaleRows: List<GradeScaleRow>,
)
