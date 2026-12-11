/*
 * ─────────────────────────────────────────────
 * Licensed under the MIT License.
 *
 * Zio is not affiliated with or endorsed by Mio.
 * Provided "as is", without warranty of any kind.
 * ─────────────────────────────────────────────
 */

package dev.schizo.client.pingbypass;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * §5 line-delimited JSON message set. The protocol version is pinned: a mismatch
 * fails loudly instead of half-working.
 */
public final class SidecarProtocol {
   public static final int VERSION = 1;

   private SidecarProtocol() {
   }

   public sealed interface Message
      permits Auth, Detach, Reattach, Panic, Ping, Ready, State, Position, Alert, Failed, Pong, Evicted {
      String type();
   }

   public record Auth(String token, int protocol) implements Message {
      @Override
      public String type() {
         return "auth";
      }
   }

   public record Detach(long ceilingMs, String afkProof) implements Message {
      @Override
      public String type() {
         return "detach";
      }
   }

   public record Reattach() implements Message {
      @Override
      public String type() {
         return "reattach";
      }
   }

   public record Panic() implements Message {
      @Override
      public String type() {
         return "panic";
      }
   }

   public record Ping() implements Message {
      @Override
      public String type() {
         return "ping";
      }
   }

   public record Ready(String profile, String mode) implements Message {
      @Override
      public String type() {
         return "ready";
      }
   }

   public record State(String state, String reason) implements Message {
      @Override
      public String type() {
         return "state";
      }
   }

   public record Position(double x, double y, double z, float yaw, float pitch) implements Message {
      @Override
      public String type() {
         return "position";
      }
   }

   public record Alert(String code, String detail) implements Message {
      @Override
      public String type() {
         return "alert";
      }
   }

   public record Failed(String code, String detail) implements Message {
      @Override
      public String type() {
         return "failed";
      }
   }

   public record Pong() implements Message {
      @Override
      public String type() {
         return "pong";
      }
   }

   public record Evicted(String reason) implements Message {
      @Override
      public String type() {
         return "evicted";
      }
   }

   public static final class ProtocolException extends Exception {
      private final String code;

      public ProtocolException(String code, String detail) {
         super(detail);
         this.code = code;
      }

      public String code() {
         return this.code;
      }
   }

   public static String encode(Message message) {
      JsonObject json = new JsonObject();
      json.addProperty("type", message.type());
      if (message instanceof Auth auth) {
         json.addProperty("token", auth.token());
         json.addProperty("protocol", auth.protocol());
      } else if (message instanceof Detach detach) {
         json.addProperty("ceilingMs", detach.ceilingMs());
         json.addProperty("afkProof", detach.afkProof());
      } else if (message instanceof Ready ready) {
         json.addProperty("profile", ready.profile());
         json.addProperty("mode", ready.mode());
      } else if (message instanceof State state) {
         json.addProperty("state", state.state());
         json.addProperty("reason", state.reason());
      } else if (message instanceof Position position) {
         json.addProperty("x", position.x());
         json.addProperty("y", position.y());
         json.addProperty("z", position.z());
         json.addProperty("yaw", position.yaw());
         json.addProperty("pitch", position.pitch());
      } else if (message instanceof Alert alert) {
         json.addProperty("code", alert.code());
         json.addProperty("detail", alert.detail());
      } else if (message instanceof Failed failed) {
         json.addProperty("code", failed.code());
         json.addProperty("detail", failed.detail());
      } else if (message instanceof Evicted evicted) {
         json.addProperty("reason", evicted.reason());
      }
      return json.toString();
   }

   /** Pinned protocol version: a mismatched client fails loudly, never half-works. */
   public static void checkAuth(Auth auth, int expectedVersion) throws ProtocolException {
      if (auth.protocol() != expectedVersion) {
         throw new ProtocolException(
            "version", "sidecar protocol " + auth.protocol() + " != " + expectedVersion
         );
      }
   }

   public static Message decode(String line) throws ProtocolException {      JsonObject json;
      try {
         json = JsonParser.parseString(line).getAsJsonObject();
      } catch (RuntimeException malformed) {
         throw new ProtocolException("malformed", "frame is not a JSON object");
      }
      if (!json.has("type")) {
         throw new ProtocolException("malformed", "frame has no type");
      }
      String type = json.get("type").getAsString();
      return switch (type) {
         case "auth" -> new Auth(
            string(json, "token"), json.has("protocol") ? json.get("protocol").getAsInt() : VERSION
         );
         case "detach" -> new Detach(
            json.has("ceilingMs") ? json.get("ceilingMs").getAsLong() : 0L,
            json.has("afkProof") ? json.get("afkProof").getAsString() : ""
         );
         case "reattach" -> new Reattach();
         case "panic" -> new Panic();
         case "ping" -> new Ping();
         case "ready" -> new Ready(string(json, "profile"), string(json, "mode"));
         case "state" -> new State(string(json, "state"), string(json, "reason"));
         case "position" -> new Position(
            number(json, "x"), number(json, "y"), number(json, "z"),
            (float) number(json, "yaw"), (float) number(json, "pitch")
         );
         case "alert" -> new Alert(string(json, "code"), string(json, "detail"));
         case "failed" -> new Failed(string(json, "code"), string(json, "detail"));
         case "pong" -> new Pong();
         case "evicted" -> new Evicted(string(json, "reason"));
         default -> throw new ProtocolException("mode", "unknown message type: " + type);
      };
   }

   private static String string(JsonObject json, String key) throws ProtocolException {
      if (!json.has(key)) {
         throw new ProtocolException("malformed", "missing field " + key);
      }
      return json.get(key).getAsString();
   }

   private static double number(JsonObject json, String key) throws ProtocolException {
      if (!json.has(key)) {
         throw new ProtocolException("malformed", "missing field " + key);
      }
      return json.get(key).getAsDouble();
   }
}
