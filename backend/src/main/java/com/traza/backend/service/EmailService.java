package com.traza.backend.service;

import com.traza.backend.entity.TipoAlerta;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    @Value("${resend.api.key}")
    private String resendApiKey;

    private final RestTemplate restTemplate = new RestTemplate();

    public void sendWelcomeEmail(String to, String firstName, String empresaNombre) {
        try {
            String subject = "Bienvenido a Traza";
            String html = buildWelcomeEmailHtml(firstName, empresaNombre);
            sendResendEmail(to, subject, html);
            log.info("Email de bienvenida enviado a {}", to);
        } catch (Exception e) {
            log.error("Error al enviar email de bienvenida a {}: {}", to, e.getMessage());
        }
    }

    public void sendStockAlertEmail(String to, String productName, String sku,
                                    TipoAlerta tipo, String mensaje) {
        try {
            String subject = String.format("[Traza] Alerta de inventario: %s", productName);
            String html = buildStockAlertEmailHtml(productName, sku, tipo, mensaje);
            sendResendEmail(to, subject, html);
            log.info("Email de alerta {} enviado a {} para SKU={}", tipo, to, sku);
        } catch (Exception e) {
            log.error("Error al enviar email de alerta a {}: {}", to, e.getMessage());
        }
    }

    private void sendResendEmail(String to, String subject, String htmlContent) {
        if (resendApiKey == null || resendApiKey.isBlank()) {
            log.info("Sin RESEND_API_KEY: no se envia el correo '{}' a {}", subject, to);
            return;
        }

        String url = "https://api.resend.com/emails";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(resendApiKey);

        Map<String, Object> body = Map.of(
                "from", "Traza <onboarding@resend.dev>",
                "to", List.of(to),
                "subject", subject,
                "html", htmlContent
        );

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
        restTemplate.postForEntity(url, request, String.class);
    }

    private String buildWelcomeEmailHtml(String firstName, String empresaNombre) {
        return String.format("""
                <!DOCTYPE html>
                <html lang="es">
                <head><meta charset="UTF-8"/><title>Bienvenido a Traza</title></head>
                <body style="margin:0;padding:0;background-color:#f3f4f6;font-family:Arial,sans-serif;">
                  <table width="100%%" cellpadding="0" cellspacing="0">
                    <tr><td align="center" style="padding:40px 0;">
                      <table width="600" cellpadding="0" cellspacing="0"
                             style="background:#ffffff;border-radius:8px;box-shadow:0 2px 8px rgba(0,0,0,0.08);">
                        <tr><td style="background:#2563eb;border-radius:8px 8px 0 0;padding:28px 40px;">
                          <h1 style="color:#ffffff;margin:0;font-size:22px;letter-spacing:1px;">Traza</h1>
                        </td></tr>
                        <tr><td style="padding:40px;">
                          <h2 style="color:#1e293b;margin-top:0;">¡Bienvenido, %s!</h2>
                          <p style="color:#475569;line-height:1.7;">
                            Tu cuenta ha sido creada exitosamente y tu empresa
                            <strong>%s</strong> ya está registrada en Traza.
                          </p>
                          <p style="color:#475569;line-height:1.7;">
                            Ahora puedes gestionar tu inventario, registrar ventas y monitorear
                            el estado de tu negocio desde un solo lugar.
                          </p>
                          <p style="color:#475569;line-height:1.7;">
                            Si tienes alguna duda, no dudes en contactarnos.
                          </p>
                        </td></tr>
                        <tr><td style="background:#f8fafc;border-radius:0 0 8px 8px;padding:20px 40px;text-align:center;">
                          <p style="color:#94a3b8;font-size:12px;margin:0;">
                            &copy; 2026 Traza &mdash; Sistema de gestión para MyPEs
                          </p>
                        </td></tr>
                      </table>
                    </td></tr>
                  </table>
                </body>
                </html>
                """, firstName, empresaNombre);
    }

    private String buildStockAlertEmailHtml(String productName, String sku,
                                            TipoAlerta tipo, String mensaje) {
        String color = tipo == TipoAlerta.STOCK_AGOTADO ? "#dc2626" : "#d97706";
        String badge = tipo == TipoAlerta.STOCK_AGOTADO ? "AGOTADO" : "STOCK BAJO";

        return String.format("""
                <!DOCTYPE html>
                <html lang="es">
                <head><meta charset="UTF-8"/><title>Alerta de inventario</title></head>
                <body style="margin:0;padding:0;background-color:#f3f4f6;font-family:Arial,sans-serif;">
                  <table width="100%%" cellpadding="0" cellspacing="0">
                    <tr><td align="center" style="padding:40px 0;">
                      <table width="600" cellpadding="0" cellspacing="0"
                             style="background:#ffffff;border-radius:8px;box-shadow:0 2px 8px rgba(0,0,0,0.08);">
                        <tr><td style="background:#1e293b;border-radius:8px 8px 0 0;padding:28px 40px;">
                          <h1 style="color:#ffffff;margin:0;font-size:22px;letter-spacing:1px;">Traza</h1>
                        </td></tr>
                        <tr><td style="padding:40px;">
                          <div style="border-left:4px solid %s;padding-left:16px;margin-bottom:24px;">
                            <span style="display:inline-block;background:%s;color:#ffffff;
                                         font-size:11px;font-weight:bold;padding:3px 10px;
                                         border-radius:4px;letter-spacing:1px;">%s</span>
                            <h2 style="color:#1e293b;margin:8px 0 0;">Alerta de inventario</h2>
                          </div>
                          <table cellpadding="0" cellspacing="0" style="width:100%%;margin-bottom:24px;">
                            <tr>
                              <td style="padding:10px 0;color:#64748b;font-size:14px;width:120px;">Producto</td>
                              <td style="padding:10px 0;color:#1e293b;font-weight:bold;">%s</td>
                            </tr>
                            <tr style="background:#f8fafc;">
                              <td style="padding:10px 8px;color:#64748b;font-size:14px;">SKU</td>
                              <td style="padding:10px 8px;color:#1e293b;font-family:monospace;">%s</td>
                            </tr>
                            <tr>
                              <td style="padding:10px 0;color:#64748b;font-size:14px;">Detalle</td>
                              <td style="padding:10px 0;color:#1e293b;">%s</td>
                            </tr>
                          </table>
                          <p style="color:#475569;line-height:1.7;">
                            Ingresa a Traza para revisar y reponer el stock.
                          </p>
                        </td></tr>
                        <tr><td style="background:#f8fafc;border-radius:0 0 8px 8px;padding:20px 40px;text-align:center;">
                          <p style="color:#94a3b8;font-size:12px;margin:0;">
                            &copy; 2026 Traza &mdash; Sistema de gestión para MyPEs
                          </p>
                        </td></tr>
                      </table>
                    </td></tr>
                  </table>
                </body>
                </html>
                """, color, color, badge, productName, sku, mensaje);
    }
}
