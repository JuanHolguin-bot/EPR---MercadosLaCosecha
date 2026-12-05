import { apiRequest } from './api';

export interface ChatbotMessageResponse {
  respuesta: string;
}

export function enviarMensajeChatbot(message: string, sessionId: string): Promise<ChatbotMessageResponse> {
  return apiRequest<ChatbotMessageResponse>('/api/chatbot/mensajes', {
    method: 'POST',
    body: JSON.stringify({ message, sessionId }),
  });
}
