import { useEffect, useRef, useState } from 'react';
import {
  AlertCircle,
  CheckCircle2,
  MessageCircle,
  Minus,
  RotateCcw,
  Send,
  Sparkles,
} from 'lucide-react';
import { aiApi } from '../../api/aiApi';

const QUICK_PROMPTS = [
  'Làm đồ án IoT và thuyết trình ngày mai',
  'Quay sự kiện và thu âm sáng thứ 5',
  'Hạn mức sinh viên và mức phạt trả trễ?',
];

export default function AiBorrowAssistant({
  isBorrower,
  tuNgay,
  denNgay,
  onApplySuggestion,
}) {
  const [open, setOpen] = useState(false);
  const [input, setInput] = useState('');
  const [loading, setLoading] = useState(false);
  const [messages, setMessages] = useState([]);
  const endRef = useRef(null);
  const inputRef = useRef(null);

  useEffect(() => {
    if (open) {
      endRef.current?.scrollIntoView({ behavior: 'smooth' });
    }
  }, [open, messages, loading]);

  useEffect(() => {
    if (open) {
      inputRef.current?.focus();
    }
  }, [open]);

  const sendMessage = async (promptText) => {
    const q = (promptText ?? input).trim();
    if (!q || loading) return;

    const userMsgId = `u-${Date.now()}`;
    setOpen(true);
    setInput('');
    setMessages((prev) => [...prev, { id: userMsgId, role: 'user', text: q }]);
    setLoading(true);

    try {
      const payload = {
        cauHoi: q,
        tuNgay: tuNgay ? (tuNgay.length === 16 ? `${tuNgay}:00` : tuNgay) : null,
        denNgay: denNgay ? (denNgay.length === 16 ? `${denNgay}:00` : denNgay) : null,
      };
      const res = await aiApi.assistBorrow(payload);
      const data = res.data || null;
      setMessages((prev) => [
        ...prev,
        {
          id: `a-${Date.now()}`,
          role: 'assistant',
          data,
          appliedMsg: '',
        },
      ]);
    } catch (err) {
      setMessages((prev) => [
        ...prev,
        {
          id: `e-${Date.now()}`,
          role: 'error',
          text:
            err.response?.data?.message ||
            'Không thể kết nối Trợ lý AI. Vui lòng thử lại.',
        },
      ]);
    } finally {
      setLoading(false);
    }
  };

  const handleSubmit = (e) => {
    e.preventDefault();
    sendMessage(input);
  };

  const handleApply = async (msgId, aiData) => {
    if (!aiData || !onApplySuggestion) return;
    const summary = await onApplySuggestion(aiData);
    if (summary) {
      setMessages((prev) =>
        prev.map((m) => (m.id === msgId ? { ...m, appliedMsg: summary } : m))
      );
    }
  };

  const handleClear = () => {
    if (loading) return;
    setMessages([]);
    setInput('');
    inputRef.current?.focus();
  };

  if (!open) {
    return (
      <div className="fixed right-5 bottom-5 z-50">
        <button
          type="button"
          onClick={() => setOpen(true)}
          aria-label="Mở khung chat Trợ lý AI"
          className="group relative inline-flex items-center gap-2 rounded-full bg-[#C8102E] px-4 py-3 text-xs font-semibold text-white shadow-lg transition hover:-translate-y-0.5 hover:bg-[#A30D25] hover:shadow-xl focus:outline-none focus:ring-2 focus:ring-[#C8102E]/40 focus:ring-offset-2"
        >
          <span className="relative flex h-5 w-5 items-center justify-center">
            <MessageCircle className="h-5 w-5" />
            <span className="absolute -top-0.5 -right-0.5 h-2.5 w-2.5 rounded-full border-2 border-[#C8102E] bg-emerald-400" />
          </span>
          <span>Trợ lý AI</span>
        </button>
      </div>
    );
  }

  return (
    <aside
      aria-label="Khung chat Trợ lý AI PTIT"
      className="fixed right-5 bottom-5 z-50 flex h-[520px] max-h-[calc(100vh-5rem)] w-[370px] max-w-[calc(100vw-2rem)] flex-col overflow-hidden rounded-lg border border-[#D8DCE3] bg-white shadow-2xl"
    >
      {/* Messenger-style Header */}
      <header className="flex shrink-0 items-center justify-between gap-2 bg-[#C8102E] px-3.5 py-2.5 text-white">
        <div className="flex min-w-0 items-center gap-2.5">
          <div className="relative flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-white/15">
            <Sparkles className="h-4 w-4 text-white" />
            <span className="absolute right-0 bottom-0 h-2.5 w-2.5 rounded-full border-2 border-[#C8102E] bg-emerald-400" />
          </div>
          <div className="min-w-0">
            <div className="truncate text-[13px] font-semibold leading-tight">
              Trợ lý AI PTIT
            </div>
            <div className="truncate text-[10.5px] text-white/85">
              Gemini AI · Tồn kho thời gian thực
            </div>
          </div>
        </div>

        <div className="flex shrink-0 items-center gap-1">
          {messages.length > 0 && (
            <button
              type="button"
              onClick={handleClear}
              disabled={loading}
              title="Làm mới cuộc trò chuyện"
              aria-label="Làm mới cuộc trò chuyện"
              className="rounded-full p-1.5 text-white/85 transition hover:bg-white/15 hover:text-white disabled:opacity-50"
            >
              <RotateCcw className="h-3.5 w-3.5" />
            </button>
          )}
          <button
            type="button"
            onClick={() => setOpen(false)}
            title="Thu gọn khung chat"
            aria-label="Thu gọn khung chat"
            className="rounded-full p-1.5 text-white/85 transition hover:bg-white/15 hover:text-white"
          >
            <Minus className="h-4 w-4" />
          </button>
        </div>
      </header>

      {/* Scrollable Thread */}
      <div className="flex-1 space-y-3 overflow-y-auto bg-[#F8FAFC] p-3 text-xs">
        {/* Opening Greeting Bubble */}
        <div className="flex items-start gap-2">
          <div className="mt-0.5 flex h-6 w-6 shrink-0 items-center justify-center rounded-full border border-[#FECDD3] bg-[#FFF1F2] text-[#C8102E]">
            <Sparkles className="h-3 w-3" />
          </div>
          <div className="max-w-[85%] space-y-2">
            <div className="rounded-2xl rounded-tl-sm border border-[#E5E7EB] bg-white px-3 py-2 leading-relaxed text-[#111827] shadow-xs">
              Xin chào! Mình là <strong>Trợ lý AI PTIT</strong>. Hãy mô tả nhu cầu học
              tập, thuyết trình hoặc hỏi quy định mượn trả — mình sẽ kiểm tra tồn kho
              thật và gợi ý thiết bị phù hợp.
            </div>
            {messages.length === 0 && (
              <div className="flex flex-wrap gap-1.5">
                {QUICK_PROMPTS.map((chip) => (
                  <button
                    key={chip}
                    type="button"
                    disabled={loading}
                    onClick={() => sendMessage(chip)}
                    className="rounded-full border border-[#D8DCE3] bg-white px-2.5 py-1 text-left text-[11px] font-medium text-[#374151] transition hover:border-[#FECDD3] hover:bg-[#FFF1F2] hover:text-[#C8102E] disabled:opacity-50"
                  >
                    {chip}
                  </button>
                ))}
              </div>
            )}
          </div>
        </div>

        {/* Messages */}
        {messages.map((msg) => {
          if (msg.role === 'user') {
            return (
              <div key={msg.id} className="flex justify-end">
                <div className="max-w-[82%] rounded-2xl rounded-br-sm bg-[#C8102E] px-3 py-2 leading-relaxed text-white shadow-xs">
                  {msg.text}
                </div>
              </div>
            );
          }

          if (msg.role === 'error') {
            return (
              <div key={msg.id} className="flex items-start gap-2">
                <div className="mt-0.5 flex h-6 w-6 shrink-0 items-center justify-center rounded-full border border-rose-200 bg-[#FFF1F2] text-[#C8102E]">
                  <AlertCircle className="h-3.5 w-3.5" />
                </div>
                <div className="max-w-[85%] rounded-2xl rounded-tl-sm border border-rose-200 bg-[#FFF1F2] px-3 py-2 leading-relaxed text-rose-900">
                  {msg.text}
                </div>
              </div>
            );
          }

          const res = msg.data;
          if (!res) return null;

          return (
            <div key={msg.id} className="flex items-start gap-2">
              <div className="mt-0.5 flex h-6 w-6 shrink-0 items-center justify-center rounded-full border border-[#FECDD3] bg-[#FFF1F2] text-[#C8102E]">
                <Sparkles className="h-3 w-3" />
              </div>
              <div className="min-w-0 flex-1 space-y-2 rounded-2xl rounded-tl-sm border border-[#E5E7EB] bg-white px-3 py-2.5 shadow-xs">
                <div className="flex items-center justify-between gap-2">
                  <span
                    className={`inline-flex items-center rounded-full px-2 py-0.5 text-[10px] font-medium ${
                      res.dungGemini
                        ? 'bg-[#DCFCE7] text-[#15803D]'
                        : 'border border-[#D8DCE3] bg-[#F9FAFB] text-[#4B5563]'
                    }`}
                  >
                    {res.nguonPhanTich}
                  </span>
                </div>

                <p className="leading-relaxed text-[#111827]">{res.traLoi}</p>

                {res.goiYThietBi?.length > 0 && (
                  <div className="space-y-1.5 pt-0.5">
                    {res.goiYThietBi.map((item) => (
                      <div
                        key={item.mauTbId}
                        className="flex items-start justify-between gap-2 rounded-md border border-[#E5E7EB] bg-[#F9FAFB] px-2.5 py-2"
                      >
                        <div className="min-w-0">
                          <div className="font-semibold leading-snug text-[#111827]">
                            {item.tenMauTb}{' '}
                            <span className="font-mono font-normal text-[#C8102E]">
                              × {item.soLuongDeXuat}
                            </span>
                          </div>
                          <div className="mt-0.5 text-[10.5px] leading-snug text-[#6B7280]">
                            {item.lyDo}
                          </div>
                        </div>
                        <span className="tabular-nums shrink-0 rounded-full bg-[#DCFCE7] px-2 py-0.5 text-[10px] font-medium text-[#15803D]">
                          Còn {item.soLuongKhaDung}
                        </span>
                      </div>
                    ))}

                    {res.mucDichDeXuat && (
                      <div className="px-0.5 text-[10.5px] text-[#6B7280]">
                        Mục đích gợi ý:{' '}
                        <strong className="text-[#374151]">{res.mucDichDeXuat}</strong>
                      </div>
                    )}

                    {isBorrower && (
                      <button
                        type="button"
                        onClick={() => handleApply(msg.id, res)}
                        className="flex w-full items-center justify-center gap-1.5 rounded-md bg-[#C8102E] px-3 py-1.5 text-[11.5px] font-semibold text-white transition hover:bg-[#A30D25]"
                      >
                        <Sparkles className="h-3.5 w-3.5" />
                        Áp dụng vào phiếu mượn
                      </button>
                    )}
                  </div>
                )}

                {msg.appliedMsg && (
                  <div className="flex items-start gap-1.5 rounded-md border border-emerald-200 bg-emerald-50 px-2.5 py-1.5 text-[11px] font-medium text-emerald-800">
                    <CheckCircle2 className="mt-0.5 h-3.5 w-3.5 shrink-0 text-emerald-600" />
                    <span>{msg.appliedMsg}</span>
                  </div>
                )}

                {res.ghiChuChinhSach?.length > 0 && (
                  <div className="flex flex-wrap gap-1 border-t border-[#E5E7EB] pt-2 text-[10px] text-[#6B7280]">
                    {res.ghiChuChinhSach.map((note) => (
                      <span
                        key={note}
                        className="rounded border border-[#E5E7EB] bg-[#F9FAFB] px-1.5 py-0.5"
                      >
                        {note}
                      </span>
                    ))}
                  </div>
                )}
              </div>
            </div>
          );
        })}

        {/* Typing Bubble */}
        {loading && (
          <div className="flex items-start gap-2">
            <div className="mt-0.5 flex h-6 w-6 shrink-0 items-center justify-center rounded-full border border-[#FECDD3] bg-[#FFF1F2] text-[#C8102E]">
              <Sparkles className="h-3 w-3" />
            </div>
            <div className="inline-flex items-center gap-2 rounded-2xl rounded-tl-sm border border-[#E5E7EB] bg-white px-3 py-2 text-[#6B7280] shadow-xs">
              <span className="inline-flex items-center gap-1">
                <span className="h-1.5 w-1.5 animate-bounce rounded-full bg-[#C8102E] [animation-delay:-0.3s]" />
                <span className="h-1.5 w-1.5 animate-bounce rounded-full bg-[#C8102E] [animation-delay:-0.15s]" />
                <span className="h-1.5 w-1.5 animate-bounce rounded-full bg-[#C8102E]" />
              </span>
              <span className="text-[11px]">Đang kiểm tra tồn kho...</span>
            </div>
          </div>
        )}

        <div ref={endRef} />
      </div>

      {/* Composer */}
      <form
        onSubmit={handleSubmit}
        className="flex shrink-0 items-center gap-2 border-t border-[#E5E7EB] bg-white px-3 py-2.5"
      >
        <input
          ref={inputRef}
          type="text"
          value={input}
          maxLength={500}
          onChange={(e) => setInput(e.target.value)}
          placeholder="Nhập nhu cầu mượn hoặc câu hỏi..."
          className="flex-1 rounded-full border border-[#D8DCE3] bg-[#F8FAFC] px-3.5 py-1.5 text-xs text-[#111827] transition focus:border-[#C8102E] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#C8102E]/15"
        />
        <button
          type="submit"
          disabled={loading || !input.trim()}
          aria-label="Gửi tin nhắn"
          className="inline-flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-[#C8102E] text-white transition hover:bg-[#A30D25] disabled:cursor-not-allowed disabled:bg-neutral-300"
        >
          <Send className="h-3.5 w-3.5" />
        </button>
      </form>
    </aside>
  );
}
