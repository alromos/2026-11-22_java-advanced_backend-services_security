package by.alromos.java.advanced.security.secret;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Locale;
import java.util.Optional;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@Controller
public class SecretController {

  static final int MAX_TEXT_LENGTH = 10_000;

  private final SecretStore secretStore;

  public SecretController(SecretStore secretStore) {
    this.secretStore = secretStore;
  }

  @GetMapping("/")
  public String home() {
    return "redirect:/secrets/new";
  }

  @GetMapping("/secrets/new")
  public String form(HttpServletResponse response) {
    noStore(response);
    return "secret-form";
  }

  @PostMapping("/secrets")
  public String create(@RequestParam(name = "text", required = false) String text,
      Model model, HttpServletResponse response) {
    noStore(response);
    if (text == null || text.isBlank()) {
      return invalid(model, response, "Please enter the secret text.");
    }
    if (text.length() > MAX_TEXT_LENGTH) {
      return invalid(model, response,
          "The secret must be at most " + MAX_TEXT_LENGTH + " characters long.");
    }
    String token = secretStore.save(text);
    String link = ServletUriComponentsBuilder.fromCurrentContextPath()
        .path("/secrets/{token}")
        .buildAndExpand(token)
        .toUriString();
    model.addAttribute("link", link);
    return "secret-created";
  }

  @GetMapping("/secrets/{token}")
  public String view(@PathVariable String token, Model model, HttpServletRequest request,
      HttpServletResponse response) {
    noStore(response);
    // HEAD is routed here too, and browsers prefetch/prerender with the user's cookie.
    // Neither is a real reveal, so answer without consuming the secret.
    if (HttpMethod.HEAD.matches(request.getMethod())) {
      response.setStatus(HttpStatus.METHOD_NOT_ALLOWED.value());
      response.setHeader(HttpHeaders.ALLOW, HttpMethod.GET.name());
      return null;
    }
    if (isPrefetch(request)) {
      response.setStatus(HttpStatus.SERVICE_UNAVAILABLE.value());
      return null;
    }
    Optional<String> secret = secretStore.consume(token);
    if (secret.isEmpty()) {
      response.setStatus(HttpStatus.NOT_FOUND.value());
      return "secret-not-found";
    }
    model.addAttribute("text", secret.get());
    return "secret-view";
  }

  private static boolean isPrefetch(HttpServletRequest request) {
    for (String name : new String[] {"Sec-Purpose", "Purpose"}) {
      String value = request.getHeader(name);
      if (value != null && value.toLowerCase(Locale.ROOT).contains("prefetch")) {
        return true;
      }
    }
    return false;
  }

  private String invalid(Model model, HttpServletResponse response, String message) {
    response.setStatus(HttpStatus.BAD_REQUEST.value());
    model.addAttribute("error", message);
    return "secret-form";
  }

  private void noStore(HttpServletResponse response) {
    response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
  }

}
