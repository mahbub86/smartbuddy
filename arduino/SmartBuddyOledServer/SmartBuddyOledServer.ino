#include <Arduino.h>
#include <U8g2lib.h>
#include <Wire.h>
#include <WiFiS3.h>

U8G2_SSD1309_128X64_NONAME0_F_HW_I2C u8g2(U8G2_R0, /* reset=*/ 4);

char ssid[] = "Ehan_IoT";
char pass[] = "mahbub123";

IPAddress local_IP(192, 168, 68, 53);
IPAddress gateway(192, 168, 68, 1);
IPAddress subnet(255, 255, 255, 0);
IPAddress dns(8, 8, 8, 8);

WiFiServer server(80);

String currentMode = "happy";
String customGrid = "";
String textMessage = "";

unsigned long lastBlinkTime = 0;
bool isBlinking = false;
bool displayDirty = true;  // redraw only when needed

void drawEyes(bool blink, int browType) {
  if (blink) {
    u8g2.drawBox(26, 28, 28, 4);
    u8g2.drawBox(74, 28, 28, 4);
  } else {
    u8g2.drawRBox(26, 16, 28, 26, 6);
    u8g2.drawRBox(74, 16, 28, 26, 6);
    u8g2.setDrawColor(0);
    u8g2.drawDisc(43, 24, 4);
    u8g2.drawDisc(91, 24, 4);
    if (browType == 1) {
      u8g2.drawTriangle(24, 12, 56, 12, 24, 22);
      u8g2.drawTriangle(72, 12, 104, 12, 104, 22);
    } else if (browType == 2) {
      u8g2.drawTriangle(24, 12, 56, 12, 56, 24);
      u8g2.drawTriangle(72, 12, 104, 12, 72, 24);
    }
    u8g2.setDrawColor(1);
  }
}

void renderFace(String mood, bool blink) {
  u8g2.clearBuffer();
  if (mood == "happy") {
    drawEyes(blink, 0);
    u8g2.drawRFrame(46, 48, 36, 10, 4);
    u8g2.drawLine(52, 53, 76, 53);
  } else if (mood == "sad") {
    drawEyes(blink, 1);
    u8g2.drawCircle(64, 62, 12, U8G2_DRAW_UPPER_LEFT | U8G2_DRAW_UPPER_RIGHT);
  } else if (mood == "angry") {
    drawEyes(blink, 2);
    u8g2.drawLine(48, 54, 56, 49);
    u8g2.drawLine(56, 49, 64, 54);
    u8g2.drawLine(64, 54, 72, 49);
    u8g2.drawLine(72, 49, 80, 54);
  } else if (mood == "sleep") {
    u8g2.drawBox(26, 30, 28, 3);
    u8g2.drawBox(74, 30, 28, 3);
    u8g2.drawCircle(64, 50, 5);
    u8g2.setFont(u8g2_font_6x10_tr);
    u8g2.drawStr(95, 16, "Z");
    u8g2.drawStr(104, 10, "z");
  } else if (mood == "surprised") {
    u8g2.drawCircle(40, 26, 13);
    u8g2.drawDisc(40, 26, 5);
    u8g2.drawCircle(88, 26, 13);
    u8g2.drawDisc(88, 26, 5);
    u8g2.drawCircle(64, 52, 7);
  }
  u8g2.sendBuffer();
}

void renderDynamicGrid() {
  u8g2.clearBuffer();
  for (int y = 0; y < 16; y++) {
    for (int x = 0; x < 16; x++) {
      int idx = y * 16 + x;
      if (idx < (int)customGrid.length() && customGrid[idx] == '1') {
        u8g2.drawBox(32 + (x * 4), y * 4, 4, 4);
      }
    }
  }
  u8g2.sendBuffer();
}

void renderTextMessage(String msg) {
  u8g2.clearBuffer();
  u8g2.setFont(u8g2_font_ncenB10_tr);
  u8g2.drawStr(10, 36, msg.c_str());
  u8g2.sendBuffer();
}

String urlDecode(String input) {
  input.replace("+", " ");
  String decoded = "";
  for (unsigned int i = 0; i < input.length(); i++) {
    if (input[i] == '%' && i + 2 < input.length()) {
      char hex[3] = { input[i + 1], input[i + 2], 0 };
      decoded += (char)strtol(hex, NULL, 16);
      i += 2;
    } else {
      decoded += input[i];
    }
  }
  return decoded;
}

String extractQueryValue(const String& request, const char* key) {
  String marker = String(key);
  int start = request.indexOf(marker);
  if (start < 0) return "";
  start += marker.length();

  int end = start;
  while (end < (int)request.length()) {
    char c = request[end];
    if (c == ' ' || c == '\r' || c == '\n' || c == '&') break;
    end++;
  }
  return request.substring(start, end);
}

void applyHttpRequest(const String& request) {
  Serial.println("--- HTTP ---");
  Serial.println(request.substring(0, min(200, (int)request.length())));

  if (request.indexOf("GET /mood?v=") >= 0) {
    String mood = extractQueryValue(request, "v=");
    mood.toLowerCase();
    if (mood == "happy" || mood == "sad" || mood == "angry" ||
        mood == "sleep" || mood == "surprised") {
      currentMode = mood;
      displayDirty = true;
      Serial.print("Mood -> ");
      Serial.println(currentMode);
    }
  } else if (request.indexOf("GET /draw?g=") >= 0) {
    customGrid = extractQueryValue(request, "g=");
    currentMode = "custom_grid";
    displayDirty = true;
    Serial.print("Draw bits=");
    Serial.println(customGrid.length());
  } else if (request.indexOf("GET /text?t=") >= 0) {
    textMessage = urlDecode(extractQueryValue(request, "t="));
    currentMode = "text";
    displayDirty = true;
    Serial.print("Text -> ");
    Serial.println(textMessage);
  }
}

void handleClient(WiFiClient& client) {
  unsigned long startMs = millis();
  String request = "";
  request.reserve(384);

  // Wait briefly for first bytes (phone LAN latency)
  while (client.connected() && !client.available() && millis() - startMs < 800) {
    delay(1);
  }

  while (client.connected() && millis() - startMs < 2000) {
    delayMicroseconds(10);  // required on R4 WiFi / WiFiS3 so stack is served
    if (!client.available()) {
      // Got a full first line already? stop waiting forever
      if (request.indexOf('\n') >= 0) break;
      delay(1);
      continue;
    }

    char c = client.read();
    request += c;

    // First request-line is enough for our GET endpoints
    if (c == '\n' && request.startsWith("GET ")) {
      break;
    }
    if (request.length() > 600) break;
  }

  if (request.length() > 0) {
    applyHttpRequest(request);
  }

  client.println("HTTP/1.1 200 OK");
  client.println("Content-Type: text/plain");
  client.println("Connection: close");
  client.println("Content-Length: 2");
  client.println();
  client.print("OK");
  client.flush();
  delay(1);
  client.stop();
}

void updateDisplayIfNeeded() {
  bool isFaceMode =
      currentMode == "happy" || currentMode == "sad" || currentMode == "angry" ||
      currentMode == "sleep" || currentMode == "surprised";

  if (isFaceMode) {
    unsigned long now = millis();
    bool blinkChanged = false;

    if (!isBlinking && now - lastBlinkTime > 2800) {
      isBlinking = true;
      lastBlinkTime = now;
      blinkChanged = true;
    } else if (isBlinking && now - lastBlinkTime > 160) {
      isBlinking = false;
      lastBlinkTime = now;
      blinkChanged = true;
    }

    if (displayDirty || blinkChanged) {
      renderFace(currentMode, isBlinking);
      displayDirty = false;
    }
  } else if (displayDirty) {
    if (currentMode == "custom_grid") {
      renderDynamicGrid();
    } else if (currentMode == "text") {
      renderTextMessage(textMessage);
    }
    displayDirty = false;
  }
}

void setup() {
  Serial.begin(115200);
  delay(500);
  Serial.println("SmartBuddy OLED server starting...");

  Wire.begin();
  u8g2.begin();
  u8g2.setContrast(255);
  renderFace("happy", false);

  WiFi.config(local_IP, dns, gateway, subnet);
  WiFi.begin(ssid, pass);

  int attempts = 0;
  while (WiFi.status() != WL_CONNECTED && attempts < 40) {
    delay(500);
    Serial.print(".");
    attempts++;
  }
  Serial.println();

  if (WiFi.status() == WL_CONNECTED) {
    IPAddress ip = WiFi.localIP();
    Serial.print("Connected. IP=");
    Serial.println(ip);

    u8g2.clearBuffer();
    u8g2.setFont(u8g2_font_ncenB08_tr);
    u8g2.drawStr(10, 22, "Static IP Ready!");
    u8g2.setCursor(10, 42);
    u8g2.print("IP: ");
    u8g2.print(ip);
    u8g2.sendBuffer();
    delay(2500);

    server.begin();
    Serial.println("HTTP server on :80");
    displayDirty = true;
  } else {
    Serial.println("WiFi FAILED");
    u8g2.clearBuffer();
    u8g2.setFont(u8g2_font_ncenB08_tr);
    u8g2.drawStr(10, 32, "WiFi FAILED");
    u8g2.sendBuffer();
  }
}

void loop() {
  // Reconnect WiFi if dropped
  if (WiFi.status() != WL_CONNECTED) {
    static unsigned long lastRetry = 0;
    if (millis() - lastRetry > 5000) {
      lastRetry = millis();
      Serial.println("WiFi lost — reconnecting...");
      WiFi.begin(ssid, pass);
    }
    return;
  }

  WiFiClient client = server.available();
  if (client) {
    handleClient(client);
  }

  updateDisplayIfNeeded();
}
