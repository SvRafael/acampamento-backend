package br.com.acampamento.acampamento_backend.util;

public final class CpfUtils {

    private CpfUtils() {}

    public static String limparDigitos(String valor) {
        if (valor == null) return "";
        return valor.replaceAll("\\D", "");
    }

    public static String formatarCpf(String cpf) {
        String digitos = limparDigitos(cpf);
        if (digitos.length() != 11) return cpf;
        return digitos.substring(0, 3) + "." +
               digitos.substring(3, 6) + "." +
               digitos.substring(6, 9) + "-" +
               digitos.substring(9, 11);
    }

    public static String mascararNomeLgpd(String nomeCompleto) {
        if (nomeCompleto == null || nomeCompleto.isBlank()) return "";
        String[] partes = nomeCompleto.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < partes.length; i++) {
            if (i > 0) sb.append(" ");
            String parte = partes[i];
            if (i == 0 || parte.length() <= 2) {
                sb.append(parte);
            } else {
                sb.append(parte.charAt(0))
                  .append("*".repeat(Math.min(parte.length() - 1, 5)));
            }
        }
        return sb.toString();
    }
}