export default {
  async fetch(request, env) {
    const cors = {
      "Access-Control-Allow-Origin": "*",
      "Access-Control-Allow-Methods": "POST, OPTIONS",
      "Access-Control-Allow-Headers": "Content-Type, Authorization"
    };

    if (request.method === "OPTIONS") {
      return new Response(null, { headers: cors });
    }

    const json = (data, status = 200) =>
      new Response(JSON.stringify(data), {
        status,
        headers: { ...cors, "Content-Type": "application/json" }
      });

    if (request.method !== "POST") {
      return json({ error: "POST method required" }, 405);
    }

    if (!env.OPENAI_API_KEY || !env.YAJI_SECRET_TOKEN) {
      return json({ error: "Server secrets are not configured" }, 500);
    }

    const auth = request.headers.get("Authorization") || "";
    if (auth !== `Bearer ${env.YAJI_SECRET_TOKEN}`) {
      return json({ error: "Unauthorized" }, 401);
    }

    try {
      const body = await request.json();
      const message = String(body.message || "").trim();

      if (!message) return json({ error: "Message is required" }, 400);
      if (message.length > 12000) {
        return json({ error: "Message is too long" }, 413);
      }

      const aiResponse = await fetch(
        "https://api.openai.com/v1/responses",
        {
          method: "POST",
          headers: {
            "Authorization": `Bearer ${env.OPENAI_API_KEY}`,
            "Content-Type": "application/json"
          },
          body: JSON.stringify({
            model: "gpt-4.1-mini",
            instructions:
              "You are Yaji, Yogesh Meena's personal AI assistant. Understand Hindi, Roman Hindi, Hinglish and English, including informal spelling and typos. Reply naturally in the language and script the user uses. Be helpful, honest and concise. Never claim to have performed an action unless it actually happened. Do not invent personal memories.",
            input: message,
            max_output_tokens: 1000
          })
        }
      );

      const result = await aiResponse.json();

      if (!aiResponse.ok) {
        return json({
          error: "AI request failed",
          details: result.error?.message || "Unknown AI error"
        }, 502);
      }

      const reply = (result.output || [])
        .flatMap(item => item.content || [])
        .filter(item => item.type === "output_text")
        .map(item => item.text)
        .join("\n");

      return json({ reply: reply || "मुझे जवाब नहीं मिला।" });
    } catch (error) {
      return json({ error: "Request failed", details: String(error) }, 500);
    }
  }
};
