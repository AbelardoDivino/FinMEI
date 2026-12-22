import 'dart:html' as html;

/// Redireciona a aba para o fluxo OAuth do backend.
void navigateToExternal(String url) {
  html.window.location.href = url;
}
