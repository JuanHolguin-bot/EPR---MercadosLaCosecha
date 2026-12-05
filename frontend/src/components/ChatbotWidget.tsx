import { useEffect, useRef, useState, type FormEvent } from 'react';
import { Bot, MessageCircle, RotateCcw, Send, X } from 'lucide-react';
import { enviarMensajeChatbot } from '../services/chatbotApi';

interface ChatMessage {
  id: string;
  role: 'user' | 'assistant';
  text: string;
}

export function ChatbotWidget() {
  const [open, setOpen] = useState(false);
  const [sessionId, setSessionId] = useState(() => crypto.randomUUID());
  const [messages, setMessages] = useState<ChatMessage[]>([]);
  const [draft, setDraft] = useState('');
  const [sending, setSending] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const endOfMessagesRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    endOfMessagesRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages, sending, error]);

  const resetConversation = () => {
    setSessionId(crypto.randomUUID());
    setMessages([]);
    setError(null);
  };

  const sendMessage = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    const message = draft.trim();
    if (!message || sending) return;

    setDraft('');
    setError(null);
    setMessages((current) => [...current, { id: crypto.randomUUID(), role: 'user', text: message }]);
    setSending(true);

    try {
      const response = await enviarMensajeChatbot(message, sessionId);
      setMessages((current) => [
        ...current,
        { id: crypto.randomUUID(), role: 'assistant', text: response.respuesta },
      ]);
    } catch (sendError) {
      setError(sendError instanceof Error ? sendError.message : 'No se pudo enviar el mensaje.');
    } finally {
      setSending(false);
    }
  };

  return (
    <div className="fixed bottom-5 right-5 z-50">
      {open && (
        <section
          aria-label="Chatbot empresarial"
          className="mb-3 flex h-[min(34rem,calc(100vh-7rem))] w-[min(24rem,calc(100vw-2.5rem))] flex-col overflow-hidden rounded-xl border border-slate-200 bg-white shadow-xl"
        >
          <header className="flex items-center justify-between bg-emerald-700 px-4 py-3 text-white">
            <div className="flex items-center gap-2">
              <Bot className="h-5 w-5" aria-hidden="true" />
              <div>
                <h2 className="text-sm font-semibold">Asistente La Cosecha</h2>
                <p className="text-xs text-emerald-100">Consultas sobre la operación</p>
              </div>
            </div>
            <div className="flex items-center gap-1">
              <button
                type="button"
                onClick={resetConversation}
                disabled={sending}
                aria-label="Iniciar conversación nueva"
                title="Iniciar conversación nueva"
                className="rounded p-1.5 hover:bg-emerald-600 disabled:cursor-not-allowed disabled:opacity-50"
              >
                <RotateCcw className="h-4 w-4" aria-hidden="true" />
              </button>
              <button
                type="button"
                onClick={() => setOpen(false)}
                aria-label="Cerrar chat"
                className="rounded p-1.5 hover:bg-emerald-600"
              >
                <X className="h-4 w-4" aria-hidden="true" />
              </button>
            </div>
          </header>

          <div className="flex-1 space-y-3 overflow-y-auto bg-slate-50 p-4" role="log" aria-live="polite">
            {messages.length === 0 && (
              <p className="rounded-lg bg-white p-3 text-sm text-slate-600 shadow-sm">
                Pregúntame por ventas, inventario o abastecimiento. Solo puedo consultar información.
              </p>
            )}
            {messages.map((message) => (
              <div
                key={message.id}
                className={`max-w-[90%] whitespace-pre-wrap rounded-lg px-3 py-2 text-sm ${
                  message.role === 'user'
                    ? 'ml-auto bg-emerald-700 text-white'
                    : 'bg-white text-slate-800 shadow-sm'
                }`}
              >
                {message.text}
              </div>
            ))}
            {sending && <p className="text-xs text-slate-500" role="status">Consultando...</p>}
            {error && <p className="rounded-lg bg-red-50 p-3 text-sm text-red-700">{error}</p>}
            <div ref={endOfMessagesRef} />
          </div>

          <form onSubmit={sendMessage} className="flex items-center gap-2 border-t border-slate-200 bg-white p-3">
            <label htmlFor="chatbot-message" className="sr-only">Mensaje para el asistente</label>
            <input
              id="chatbot-message"
              value={draft}
              onChange={(event) => setDraft(event.target.value)}
              maxLength={2000}
              placeholder="Escribe tu consulta..."
              disabled={sending}
              className="min-w-0 flex-1 rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-emerald-600 focus:ring-2 focus:ring-emerald-100 disabled:bg-slate-100"
            />
            <button
              type="submit"
              disabled={sending || !draft.trim()}
              aria-label="Enviar mensaje"
              className="rounded-lg bg-emerald-700 p-2 text-white hover:bg-emerald-800 disabled:cursor-not-allowed disabled:opacity-50"
            >
              <Send className="h-4 w-4" aria-hidden="true" />
            </button>
          </form>
        </section>
      )}

      <button
        type="button"
        onClick={() => setOpen((current) => !current)}
        aria-label={open ? 'Cerrar asistente' : 'Abrir asistente'}
        aria-expanded={open}
        className="ml-auto flex h-14 w-14 items-center justify-center rounded-full bg-emerald-700 text-white shadow-lg transition hover:bg-emerald-800"
      >
        {open ? <X className="h-6 w-6" aria-hidden="true" /> : <MessageCircle className="h-6 w-6" aria-hidden="true" />}
      </button>
    </div>
  );
}
