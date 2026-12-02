import { useState } from "react";
import {
  Bot,
  MessageCircle,
  X,
  Send,
  Sparkles,
  ShoppingBag,
} from "lucide-react";
import { chatApis } from "../../shared/services/chat";
import type { Product } from "../../shared/types";
import ReactMarkdown from "react-markdown";
import AiProductCard from "./AiProductCard";
import { useLocation, useParams } from "react-router";
import { AnimatePresence, motion } from "motion/react";
interface ChatMessage {
  role: "user" | "assistant";
  content: string;
  products?: Product[];
}

function AiChatWidget() {
  const [isOpen, setIsOpen] = useState(false);
  const [input, setInput] = useState("");
  const [conversationId, setConversationId] = useState(() =>
    crypto.randomUUID(),
  );
  const [messages, setMessages] = useState<ChatMessage[]>([]);
  const [isLoading, setIsLoading] = useState(false);
  const { pathname } = useLocation();
  const { id } = useParams<{ id: string }>();
  const [isSummarizing, setIsSummarizing] = useState(false);
  const isProductPage = pathname.startsWith("/product/") && Boolean(id);
  //Send message to assitant
  const sendMessage = async () => {
    const message = input.trim();

    if (!message || isLoading) return;

    setMessages((prev) => [...prev, { role: "user", content: message }]);

    setInput("");
    setIsLoading(true);

    try {
      const response = await chatApis.sendMessage({ message, conversationId });

      setMessages((prev) => [
        ...prev,
        {
          role: "assistant",
          content: response.message,
          products: response.products,
        },
      ]);
    } catch (error) {
      console.error("AI chat error:", error);

      setMessages((prev) => [
        ...prev,
        {
          role: "assistant",
          content: "Sorry, something went wrong. Please try again.",
        },
      ]);
    } finally {
      setIsLoading(false);
    }
  };

  //generate product summary

  console.log("messages ", messages);

  const handleProductSummary = async () => {
    if (!id) return;

    setIsSummarizing(true);

    try {
      const response = await chatApis.getProductSummary(Number(id));

      setMessages((prev) => [
        ...prev,
        {
          role: "assistant",
          content: response.message,
          products: response.products,
        },
      ]);
    } catch (error) {
      console.error("Error generating product summary:", error);
    } finally {
      setIsSummarizing(false);
    }
  };
  const startNewChat = () => {
    setMessages([]);
    setInput("");
    setConversationId(crypto.randomUUID());
  };
  return (
    <div className="fixed bottom-5 right-4 z-50 flex flex-col items-end sm:bottom-6 sm:right-6">
      <AnimatePresence>
        {isOpen && (
          <motion.div
            initial={{ opacity: 0, y: 18, scale: 0.96 }}
            animate={{ opacity: 1, y: 0, scale: 1 }}
            exit={{ opacity: 0, y: 12, scale: 0.97 }}
            transition={{ duration: 0.22, ease: [0.22, 1, 0.36, 1] }}
            style={{ transformOrigin: "bottom right" }}
            className="mb-4 flex h-[min(640px,calc(100dvh-7rem))] w-[calc(100vw-2rem)] max-w-[410px] flex-col overflow-hidden rounded-[28px] border border-slate-200/80 bg-white shadow-[0_24px_80px_-20px_rgba(15,23,42,0.35)] ring-1 ring-black/[0.03]"
          >
            {/* Header */}
            <div className="relative overflow-hidden bg-gradient-to-br from-slate-950 via-slate-900 to-indigo-950 px-5 py-5 text-white">
              <div className="absolute -right-8 -top-12 h-36 w-36 rounded-full bg-indigo-400/15 blur-2xl" />
              <div className="relative flex items-center justify-between">
                <div className="flex items-center gap-3">
                  <div className="relative flex h-11 w-11 items-center justify-center rounded-2xl bg-white/10 ring-1 ring-white/15">
                    <Bot className="h-5 w-5 text-indigo-100" />
                    <span className="absolute -bottom-0.5 -right-0.5 h-3 w-3 rounded-full border-2 border-slate-900 bg-emerald-400" />
                  </div>
                  <div>
                    <h3 className="text-sm font-bold tracking-wide">
                      Shopping assistant
                    </h3>
                    <p className="mt-0.5 flex items-center gap-1.5 text-xs text-slate-300">
                      <Sparkles className="h-3 w-3 text-indigo-200" /> Here to
                      help you find the right fit
                    </p>
                  </div>
                </div>
                <button
                  onClick={() => setIsOpen(false)}
                  aria-label="Close shopping assistant"
                  className="rounded-xl p-2 text-slate-300 transition hover:bg-white/10 hover:text-white"
                >
                  <X size={18} />
                </button>
              </div>
            </div>
            {isProductPage && (
              <div className="border-b border-slate-100 bg-indigo-50/50 px-4 py-3">
                <button
                  onClick={handleProductSummary}
                  disabled={isSummarizing}
                  className="flex w-full items-center justify-center gap-2 rounded-xl bg-white px-3 py-2.5 text-sm font-semibold text-indigo-950 shadow-sm ring-1 ring-indigo-100 transition hover:bg-indigo-50 disabled:cursor-not-allowed disabled:opacity-60"
                >
                  <Sparkles size={16} />
                  {isSummarizing
                    ? "Generating summary..."
                    : "Summarize this product"}
                </button>
              </div>
            )}
            {/* Messages */}
            <div className="flex flex-1 flex-col gap-4 overflow-y-auto bg-slate-50/70 px-4 py-5 sm:px-5">
              {messages.length === 0 && (
                <div className="m-auto flex max-w-[280px] flex-col items-center text-center">
                  <div className="mb-4 flex h-14 w-14 items-center justify-center rounded-2xl bg-white text-indigo-600 shadow-sm ring-1 ring-slate-200">
                    <ShoppingBag className="h-6 w-6" />
                  </div>
                  <h4 className="text-base font-bold text-slate-900">
                    A better way to shop
                  </h4>
                  <p className="mt-2 text-sm leading-6 text-slate-500">
                    Tell me what you need, and I can help you find products that
                    fit.
                  </p>
                </div>
              )}

              {messages.map((message, index) => (
                <div
                  key={index}
                  className={`max-w-[90%] rounded-2xl px-4 py-3 text-sm leading-6 shadow-sm ${
                    message.role === "user"
                      ? "ml-auto rounded-br-md bg-indigo-600 text-white"
                      : "mr-auto rounded-bl-md border border-slate-200 bg-white text-slate-700"
                  }`}
                >
                  {message.role === "assistant" ? (
                    <ReactMarkdown
                      components={{
                        h1: ({ children }) => (
                          <h1 className="mb-2 text-lg font-bold text-slate-900">
                            {children}
                          </h1>
                        ),
                        h2: ({ children }) => (
                          <h2 className="mb-2 mt-3 text-base font-bold text-slate-900">
                            {children}
                          </h2>
                        ),
                        p: ({ children }) => (
                          <p className="mb-2 last:mb-0">{children}</p>
                        ),
                        ul: ({ children }) => (
                          <ul className="mb-2 list-disc space-y-1 pl-5">
                            {children}
                          </ul>
                        ),
                        li: ({ children }) => <li>{children}</li>,
                        strong: ({ children }) => (
                          <strong className="font-semibold text-slate-900">
                            {children}
                          </strong>
                        ),
                      }}
                    >
                      {message.content}
                    </ReactMarkdown>
                  ) : (
                    <p className="whitespace-pre-wrap">{message.content}</p>
                  )}

                  {message.products && message.products.length > 0 && (
                    <div className="mt-3 flex w-full flex-col gap-2">
                      {message.products.map((product) => (
                        <AiProductCard key={product.id} product={product} />
                      ))}
                    </div>
                  )}
                </div>
              ))}

              {isLoading && (
                <div className="mr-auto flex items-center gap-2 rounded-2xl rounded-bl-md border border-slate-200/80 bg-white px-4 py-3 text-sm text-slate-500 shadow-sm">
                  <span className="flex gap-1">
                    <i className="h-1.5 w-1.5 animate-bounce rounded-full bg-indigo-400 [animation-delay:-0.2s]" />
                    <i className="h-1.5 w-1.5 animate-bounce rounded-full bg-indigo-400 [animation-delay:-0.1s]" />
                    <i className="h-1.5 w-1.5 animate-bounce rounded-full bg-indigo-400" />
                  </span>
                  Thinking
                </div>
              )}
            </div>

            {/* Input */}
            <div className="border-t border-slate-200 bg-white p-3.5">
              <div className="flex items-center gap-2 rounded-2xl border border-slate-200 bg-slate-50 p-1.5 pl-3 transition focus-within:border-indigo-300 focus-within:bg-white focus-within:ring-4 focus-within:ring-indigo-500/10">
                <input
                  value={input}
                  onChange={(e) => setInput(e.target.value)}
                  onKeyDown={(e) => {
                    if (e.key === "Enter") sendMessage();
                  }}
                  placeholder="Ask me anything about products..."
                  disabled={isLoading}
                  className="min-w-0 flex-1 bg-transparent py-2 text-sm text-slate-800 outline-none placeholder:text-slate-400"
                />

                <button
                  onClick={sendMessage}
                  disabled={!input.trim() || isLoading}
                  aria-label="Send message"
                  className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-slate-900 text-white shadow-sm transition hover:bg-indigo-700 disabled:cursor-not-allowed disabled:opacity-40"
                >
                  <Send size={18} />
                </button>
              </div>
              <p className="mt-2 px-1 text-[10px] text-slate-400">
                Press Enter to send
              </p>
            </div>
          </motion.div>
        )}
      </AnimatePresence>

      {/* Floating button */}
      <motion.button
        onClick={() => setIsOpen((prev) => !prev)}
        aria-label={
          isOpen ? "Close shopping assistant" : "Open shopping assistant"
        }
        whileHover={{ scale: 1.04, y: -2 }}
        whileTap={{ scale: 0.96 }}
        className="group flex h-14 items-center justify-center gap-2 rounded-full bg-gradient-to-r from-slate-950 to-indigo-900 px-4 text-white shadow-lg shadow-indigo-950/20 transition duration-300 hover:-translate-y-0.5 hover:shadow-xl"
      >
        {isOpen ? <X size={22} /> : <MessageCircle size={22} />}
        <span className="pr-1 text-sm font-semibold">
          {isOpen ? "Close" : "Ask us"}
        </span>
      </motion.button>
    </div>
  );
}

export default AiChatWidget;
