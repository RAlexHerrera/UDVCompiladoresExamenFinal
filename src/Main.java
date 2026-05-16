package src;

import java.io.*;
import java.util.*;

public class Main {

  public static void main(String[] args) throws Exception {

    // Archivos JSON de entrada a procesar
    String[] entradas = {"input/entrada1.json", "input/entrada2.json"};

    for (int i = 0; i < entradas.length; i++) {
      System.out.println("\n=== Procesando: " + entradas[i] + " ===");

      // Limpiar estado del análisis anterior
      parser.grupos.clear();
      parser.expresiones.clear();
      parser.grupoActual.clear();

      // Iniciar lexer con el archivo actual
      FileReader fr = new FileReader(entradas[i]);
      Lexer lexer = new Lexer(fr);

      // Ejecutar análisis sintáctico y semántico
      parser p = new parser(lexer);
      p.parse();

      // Procesar grupos según la entrada
      List<String> expresiones = new ArrayList<>();
      // Cada tabla es una lista de filas, cada fila: op1, op2, operacion, resultado
      List<Map<String, Object>> tablas = new ArrayList<>();

      if (i == 0) {
        procesarEntrada1(parser.grupos, expresiones, tablas);
      } else {
        procesarEntrada2(parser.grupos, expresiones, tablas);
      }

      // Generar reporte HTML
      generarReporte(i + 1, entradas[i], expresiones, tablas);
    }
  }

  // Genera filas de proceso binario acumulado para una lista de operandos
  // Ej: [2,3,2,2,3] con ops [*,*,+,+] genera:
  //   2  *  3  = 6
  //   6  *  2  = 12
  //   12 +  2  = 14
  //   14 +  3  = 17
  static List<Map<String, String>> generarFilas(
      List<Double> operandos, List<String> operaciones) {

    List<Map<String, String>> filas = new ArrayList<>();
    double acum = operandos.get(0);

    for (int i = 1; i < operandos.size(); i++) {
      double op2 = operandos.get(i);
      String opNombre = operaciones.get(i - 1);
      double res = 0;

      switch (opNombre) {
        case "Multiplicacion": res = acum * op2; break;
        case "Suma":           res = acum + op2; break;
        case "Dividir":        res = acum / op2; break;
        case "Restar":         res = acum - op2; break;
      }

      Map<String, String> fila = new LinkedHashMap<>();
      fila.put("op1",       parser.fmt(acum));
      fila.put("op2",       parser.fmt(op2));
      fila.put("operacion", opNombre);
      fila.put("resultado", parser.fmt(res));
      filas.add(fila);
      acum = res;
    }
    return filas;
  }

  // ── Entrada 1 ──
  // Combina multiplicacion:[2,3] y suma:[2,2,3] como 2*3*2+2+3 = 17
  static void procesarEntrada1(
      List<List<Map<String, Object>>> grupos,
      List<String> expresiones,
      List<Map<String, Object>> tablas) {

    for (List<Map<String, Object>> grupo : grupos) {
      if (grupo.isEmpty()) continue;

      List<Double> opsMul  = new ArrayList<>();
      List<Double> opsSuma = new ArrayList<>();

      // Separar operandos de multiplicación y suma
      for (Map<String, Object> op : grupo) {
        String tipo = (String) op.get("operacion");
        @SuppressWarnings("unchecked")
        List<Double> nums = (List<Double>) op.get("operandos");
        if (tipo.equals("Multiplicacion")) opsMul.addAll(nums);
        else if (tipo.equals("Suma"))      opsSuma.addAll(nums);
      }

      if (opsMul.isEmpty() || opsSuma.isEmpty()) continue;

      // Construir lista de operandos: [2,3] + [2,2,3] = [2,3,2,2,3]
      // y lista de operaciones:       [*,*,+,+]
      List<Double> todosOps = new ArrayList<>(opsMul);
      todosOps.addAll(opsSuma);

      List<String> todasOps = new ArrayList<>();
      // Entre los de multiplicación: *
      for (int i = 0; i < opsMul.size() - 1; i++) todasOps.add("Multiplicacion");
      // Entre último de mul y primero de suma: *
      todasOps.add("Multiplicacion");
      // Entre los de suma: +
      for (int i = 0; i < opsSuma.size() - 1; i++) todasOps.add("Suma");

      // Construir expresión completa
      StringBuilder sb = new StringBuilder();
      for (int i = 0; i < opsMul.size(); i++) {
        sb.append(parser.fmt(opsMul.get(i))).append("*");
      }
      sb.append(parser.fmt(opsSuma.get(0)));
      for (int i = 1; i < opsSuma.size(); i++) {
        sb.append("+").append(parser.fmt(opsSuma.get(i)));
      }

      // Calcular resultado final
      double res = 1;
      for (Double v : opsMul)       res *= v;
      res *= opsSuma.get(0);
      for (int i = 1; i < opsSuma.size(); i++) res += opsSuma.get(i);

      expresiones.add(sb.toString() + " = " + parser.fmt(res));

      // Generar filas de proceso binario
      List<Map<String, String>> filas = generarFilas(todosOps, todasOps);

      Map<String, Object> tabla = new LinkedHashMap<>();
      tabla.put("titulo", "Operación 1");
      tabla.put("filas",  filas);
      tablas.add(tabla);
    }
  }

  // ── Entrada 2 ──
  static void procesarEntrada2(
      List<List<Map<String, Object>>> grupos,
      List<String> expresiones,
      List<Map<String, Object>> tablas) {

    double resOp2 = 0;
    double resOp3 = 0;
    Map<String, Object> tablaOp2 = null;
    Map<String, Object> tablaOp3 = null;

    for (List<Map<String, Object>> grupo : parser.grupos) {
      if (grupo.isEmpty()) continue;

boolean tieneMul  = false;
      boolean tieneDiv  = false;
      boolean tieneRest = false;

      for (Map<String, Object> op : grupo) {
        String tipo = (String) op.get("operacion");
        if (tipo.equals("Multiplicacion")) tieneMul  = true;
        if (tipo.equals("Dividir"))        tieneDiv  = true;
        if (tipo.equals("Restar"))         tieneRest = true;
      }

      // Op3 debe tener las tres: suma + dividir + restar
      boolean tieneDivRest = tieneDiv && tieneRest;

      if (tieneMul) {
        // ── Operación 2: (14*9) + (17+62+21) ──
        List<Double> opsMul  = new ArrayList<>();
        List<Double> opsSuma = new ArrayList<>();

        for (Map<String, Object> op : grupo) {
          String tipo = (String) op.get("operacion");
          @SuppressWarnings("unchecked")
          List<Double> nums = (List<Double>) op.get("operandos");
          if (tipo.equals("Multiplicacion")) opsMul.addAll(nums);
          else if (tipo.equals("Suma"))      opsSuma.addAll(nums);
        }

        // Calcular resultados parciales
        double resMul = 1;
        for (Double v : opsMul) resMul *= v;
        double resSuma = 0;
        for (Double v : opsSuma) resSuma += v;
        resOp2 = resMul + resSuma;

        // Expresión
        StringBuilder sbMul  = new StringBuilder();
        StringBuilder sbSuma = new StringBuilder();
        for (int i = 0; i < opsMul.size(); i++) {
          sbMul.append(parser.fmt(opsMul.get(i)));
          if (i < opsMul.size()-1) sbMul.append("*");
        }
        for (int i = 0; i < opsSuma.size(); i++) {
          sbSuma.append(parser.fmt(opsSuma.get(i)));
          if (i < opsSuma.size()-1) sbSuma.append("+");
        }
        expresiones.add("Operación 2: (" + sbMul + ")+(" + sbSuma + ") = "
                       + parser.fmt(resOp2));

        // Filas: primero proceso de multiplicación, luego resultado+suma acumulada
        // Proceso mul: 14*9 = 126
        // Luego: 126 + 17 = 143, 143 + 62 = 205, 205 + 21 = 226
        List<Double> todosOp2 = new ArrayList<>();
        todosOp2.add(resMul); // resultado de multiplicación como primer acumulado
        todosOp2.addAll(opsSuma);

        List<String> opsOp2 = new ArrayList<>();
        for (int i = 0; i < opsSuma.size(); i++) opsOp2.add("Suma");

        // Filas del proceso de multiplicación por separado
        List<Map<String, String>> filasMul = generarFilas(opsMul,
            Collections.nCopies(opsMul.size() - 1, "Multiplicacion"));

        // Filas de suma encadenada desde resultado de mul
        List<Map<String, String>> filasSuma = generarFilas(todosOp2, opsOp2);

        List<Map<String, String>> todasFilas = new ArrayList<>(filasMul);
        todasFilas.addAll(filasSuma);

        tablaOp2 = new LinkedHashMap<>();
        tablaOp2.put("titulo", "Operación 2");
        tablaOp2.put("filas",  todasFilas);

      } else if (tieneDivRest) {
        // ── Operación 3: ((56+22.45+9)/10)-(64-26) ──
        List<Double> opsSuma  = new ArrayList<>();
        List<Double> opsDiv   = new ArrayList<>();
        List<Double> opsRest  = new ArrayList<>();

        for (Map<String, Object> op : grupo) {
          String tipo = (String) op.get("operacion");
          @SuppressWarnings("unchecked")
          List<Double> nums = (List<Double>) op.get("operandos");
          if (tipo.equals("Suma"))    opsSuma.addAll(nums);
          if (tipo.equals("Dividir")) opsDiv.addAll(nums);
          if (tipo.equals("Restar"))  opsRest.addAll(nums);
        }

        // Calcular paso a paso
        double resSuma = 0;
        for (Double v : opsSuma) resSuma += v;

        double resDiv = resSuma;
        for (Double v : opsDiv) resDiv /= v;

        double resRest = opsRest.get(0);
        for (int i = 1; i < opsRest.size(); i++) resRest -= opsRest.get(i);

        resOp3 = resDiv - resRest;

        // Expresión
        StringBuilder sbS = new StringBuilder();
        StringBuilder sbD = new StringBuilder();
        StringBuilder sbR = new StringBuilder();
        for (int i=0;i<opsSuma.size();i++) { sbS.append(parser.fmt(opsSuma.get(i))); if(i<opsSuma.size()-1) sbS.append("+"); }
        for (int i=0;i<opsDiv.size();i++)  { sbD.append(parser.fmt(opsDiv.get(i)));  if(i<opsDiv.size()-1)  sbD.append("/"); }
        for (int i=0;i<opsRest.size();i++) { sbR.append(parser.fmt(opsRest.get(i))); if(i<opsRest.size()-1) sbR.append("-"); }

        expresiones.add("Operación 3: ((" + sbS + ")/" + sbD + ")-(" + sbR + ") = "
                       + parser.fmt(resOp3));

        // Filas proceso op3:
        // Paso 1: suma acumulada de [56,22.45,9]
        // Paso 2: resultado_suma / 10
        // Paso 3: resultado_div - (64-26)
        List<Map<String, String>> filasOp3 = new ArrayList<>();

        // Filas de suma
        filasOp3.addAll(generarFilas(opsSuma,
            Collections.nCopies(opsSuma.size() - 1, "Suma")));

        // Fila de división: resSuma / 10
        Map<String, String> filaDiv = new LinkedHashMap<>();
        filaDiv.put("op1",       parser.fmt(resSuma));
        filaDiv.put("op2",       parser.fmt(opsDiv.get(0)));
        filaDiv.put("operacion", "Dividir");
        filaDiv.put("resultado", parser.fmt(resDiv));
        filasOp3.add(filaDiv);

        // Fila de resta: resDiv - resRest
        Map<String, String> filaRest = new LinkedHashMap<>();
        filaRest.put("op1",       parser.fmt(resDiv));
        filaRest.put("op2",       parser.fmt(resRest));
        filaRest.put("operacion", "Restar");
        filaRest.put("resultado", parser.fmt(resOp3));
        filasOp3.add(filaRest);

        tablaOp3 = new LinkedHashMap<>();
        tablaOp3.put("titulo", "Operación 3");
        tablaOp3.put("filas",  filasOp3);
      }
    }

    // ── Operación 1: suma de resultados op2 + op3 ──
    double resOp1 = resOp2 + resOp3;
    expresiones.add(0, "Operación 1: " + parser.fmt(resOp2) + "+"
                     + parser.fmt(resOp3) + " = " + parser.fmt(resOp1));

    List<Map<String, String>> filasOp1 = new ArrayList<>();
    Map<String, String> filaOp1 = new LinkedHashMap<>();
    filaOp1.put("op1",       parser.fmt(resOp2));
    filaOp1.put("op2",       parser.fmt(resOp3));
    filaOp1.put("operacion", "Suma");
    filaOp1.put("resultado", parser.fmt(resOp1));
    filasOp1.add(filaOp1);

    Map<String, Object> tablaOp1 = new LinkedHashMap<>();
    tablaOp1.put("titulo", "Operación 1 (Op2 + Op3)");
    tablaOp1.put("filas",  filasOp1);

    // Orden: Op1, Op2, Op3
    tablas.add(tablaOp1);
    if (tablaOp2 != null) tablas.add(tablaOp2);
    if (tablaOp3 != null) tablas.add(tablaOp3);
  }

  // Genera reporte HTML con expresiones y tablas de proceso binario
  static void generarReporte(int num, String archivo,
      List<String> expresiones,
      List<Map<String, Object>> tablas) throws Exception {

    String salida = "output/reporte" + num + ".html";
    PrintWriter pw = new PrintWriter(new FileWriter(salida));

    pw.println("<!DOCTYPE html><html><head><meta charset='UTF-8'>");
    pw.println("<title>Reporte Entrada " + num + "</title>");
    pw.println("<style>");
    pw.println("body { font-family: Arial, sans-serif; max-width: 980px;");
    pw.println("       margin: 40px auto; background: #f5f5f5; padding: 0 20px; }");
    pw.println("h1 { background: #2c3e50; color: white; padding: 20px;");
    pw.println("     border-radius: 8px; margin-bottom: 30px; }");
    pw.println("h2 { color: #2c3e50; border-bottom: 2px solid #2c3e50;");
    pw.println("     padding-bottom: 6px; margin-top: 30px; }");
    pw.println("h3 { color: #555; margin: 20px 0 8px 0; font-size: 1em; }");
    pw.println(".expr { background: white; border-left: 5px solid #3498db;");
    pw.println("        padding: 14px 18px; margin: 8px 0; border-radius: 4px;");
    pw.println("        box-shadow: 0 2px 4px rgba(0,0,0,0.08); font-size: 1.1em; }");
    pw.println(".expr span { font-weight: bold; color: #2980b9; font-size: 1.15em; }");
    pw.println("table { width: 100%; border-collapse: collapse; background: white;");
    pw.println("        border-radius: 8px; overflow: hidden;");
    pw.println("        box-shadow: 0 2px 6px rgba(0,0,0,0.1); margin-bottom: 30px; }");
    pw.println("th { background: #2c3e50; color: white; padding: 12px 16px;");
    pw.println("     text-align: left; font-size: 0.95em; }");
    pw.println("td { padding: 11px 16px; border-bottom: 1px solid #ecf0f1; }");
    pw.println("tr:last-child td { border-bottom: none; }");
    pw.println("tr:nth-child(even) td { background: #f9f9f9; }");
    pw.println("tr:hover td { background: #eaf4ff; }");
    pw.println(".op-mul { color: #8e44ad; font-weight: bold; }");
    pw.println(".op-sum { color: #27ae60; font-weight: bold; }");
    pw.println(".op-div { color: #e67e22; font-weight: bold; }");
    pw.println(".op-res { color: #c0392b; font-weight: bold; }");
    pw.println(".resultado { font-weight: bold; color: #2c3e50; }");
    pw.println("</style></head><body>");

    pw.println("<h1>Reporte — Entrada " + num + "</h1>");
    pw.println("<p><strong>Archivo procesado:</strong> " + archivo + "</p>");

    // Sección 1: expresiones completas
    pw.println("<h2>Expresiones completas</h2>");
    for (String expr : expresiones) {
      pw.println("<div class='expr'><span>" + expr + "</span></div>");
    }

    // Sección 2: tabla de proceso por operación
    pw.println("<h2>Desglose por operación</h2>");

    for (Map<String, Object> tabla : tablas) {
      String titulo = (String) tabla.get("titulo");
      @SuppressWarnings("unchecked")
      List<Map<String, String>> filas = (List<Map<String, String>>) tabla.get("filas");

      pw.println("<h3>" + titulo + "</h3>");
      pw.println("<table>");
      pw.println("<tr><th>Operando 1</th><th>Operando 2</th>"
               + "<th>Operación</th><th>Resultado</th></tr>");

      for (Map<String, String> fila : filas) {
        String op  = fila.get("operacion");
        // Clase CSS según tipo de operación
        String css = op.equals("Multiplicacion") ? "op-mul"
                   : op.equals("Suma")           ? "op-sum"
                   : op.equals("Dividir")        ? "op-div" : "op-res";
        pw.println("<tr>");
        pw.println("  <td>" + fila.get("op1") + "</td>");
        pw.println("  <td>" + fila.get("op2") + "</td>");
        pw.println("  <td class='" + css + "'>" + op + "</td>");
        pw.println("  <td class='resultado'>" + fila.get("resultado") + "</td>");
        pw.println("</tr>");
      }
      pw.println("</table>");
    }

    pw.println("</body></html>");
    pw.close();
    System.out.println("Reporte generado: " + salida);
  }
}