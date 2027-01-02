import { useCallback, useEffect, useRef, useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import { AlertCircle, Bell, CheckCheck, Loader2 } from 'lucide-react';
import { muonTraApi } from '../../api/muonTraApi';
import {
  NOTIFICATION_TYPE_LABELS,
  NOTIFICATION_TYPE_STYLES,
} from '../../utils/constants';
import { formatDateTimeVN } from '../../utils/formatters';

function emitUnreadCount(count) {
  window.dispatchEvent(new CustomEvent('ptit:unread-updated', { detail: count }));
}

export default function NotificationPopover({ open, onToggle, onClose, isBorrower }) {
  const location = useLocation();
  const containerRef = useRef(null);

  const [notifications, setNotifications] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [filter, setFilter] = useState('ALL'); // 'ALL' | 'UNREAD'
  const [markingId, setMarkingId] = useState(null);
  const [markingAll, setMarkingAll] = useState(false);
  const [syncedUnread, setSyncedUnread] = useState(null);

  const computedUnread = notifications.filter((n) => !n.daDoc).length;
  const unreadCount = notifications.length > 0 || syncedUnread === null ? computedUnread : syncedUnread;

  const fetchNotifications = useCallback(async ({ showSpinner = false } = {}) => {
    if (showSpinner) setLoading(true);
    setError('');
    try {
      const res = await muonTraApi.getMyNotifications();
      const list = Array.isArray(res.data) ? res.data : [];
      setNotifications(list);
      setSyncedUnread(list.filter((n) => !n.daDoc).length);
    } catch (err) {
      setError(err.response?.data?.message || 'Không tải được danh sách thông báo.');
    } finally {
      if (showSpinner) setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchNotifications({ showSpinner: false });
    const timer = setInterval(() => {
      if (!document.hidden) fetchNotifications();
    }, 60000);
    return () => clearInterval(timer);
  }, [fetchNotifications, location.pathname]);

  useEffect(() => {
    if (open) {
      fetchNotifications({ showSpinner: notifications.length === 0 });
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [open]);

  useEffect(() => {
    const handler = (e) => {
      if (typeof e.detail === 'number') {
        setSyncedUnread(e.detail);
      }
    };
    window.addEventListener('ptit:unread-updated', handler);
    return () => window.removeEventListener('ptit:unread-updated', handler);
  }, []);

  useEffect(() => {
    if (!open) return undefined;
    const handleMouseDown = (e) => {
      if (containerRef.current && !containerRef.current.contains(e.target)) {
        onClose();
      }
    };
    const handleKeyDown = (e) => {
      if (e.key === 'Escape') {
        onClose();
      }
    };
    document.addEventListener('mousedown', handleMouseDown);
    document.addEventListener('keydown', handleKeyDown);
    return () => {
      document.removeEventListener('mousedown', handleMouseDown);
      document.removeEventListener('keydown', handleKeyDown);
    };
  }, [open, onClose]);

  const handleMarkRead = async (id) => {
    setMarkingId(id);
    setError('');
    try {
      await muonTraApi.markNotificationRead(id);
      setNotifications((prev) => {
        const next = prev.map((tb) => (tb.id === id ? { ...tb, daDoc: true } : tb));
        const nextUnread = next.filter((tb) => !tb.daDoc).length;
        setSyncedUnread(nextUnread);
        emitUnreadCount(nextUnread);
        return next;
      });
    } catch (err) {
      setError(err.response?.data?.message || 'Không thể đánh dấu thông báo đã đọc.');
    } finally {
      setMarkingId(null);
    }
  };

  const handleMarkAllRead = async () => {
    setMarkingAll(true);
    setError('');
    try {
      await muonTraApi.markAllNotificationsRead();
      setNotifications((prev) => prev.map((tb) => ({ ...tb, daDoc: true })));
      setSyncedUnread(0);
      emitUnreadCount(0);
    } catch (err) {
      setError(err.response?.data?.message || 'Không thể đánh dấu tất cả đã đọc.');
    } finally {
      setMarkingAll(false);
    }
  };

  const visibleItems =
    filter === 'UNREAD' ? notifications.filter((tb) => !tb.daDoc) : notifications;

  return (
    <div className="relative" ref={containerRef}>
      <button
        type="button"
        onClick={onToggle}
        title="Thông báo và nhắc hạn trả"
        aria-label="Thông báo"
        aria-expanded={open}
        aria-haspopup="dialog"
        className={`relative inline-flex h-8 w-8 shrink-0 items-center justify-center rounded transition ${
          open
            ? 'bg-[#FFF1F2] text-[#C8102E]'
            : 'text-[#4B5563] hover:bg-[#FFF1F2] hover:text-[#C8102E]'
        }`}
      >
        <Bell className="h-[17px] w-[17px]" />
        {unreadCount > 0 && (
          <span className="tabular-nums absolute top-0.5 right-0.5 inline-flex min-w-[16px] items-center justify-center rounded-full bg-[#C8102E] px-1 text-[10px] font-semibold leading-4 text-white">
            {unreadCount > 99 ? '99+' : unreadCount}
          </span>
        )}
      </button>

      {open && (
        <div
          role="dialog"
          aria-label="Danh sách thông báo"
          className="fixed top-[58px] right-3 z-50 w-[360px] max-w-[calc(100vw-1.5rem)] overflow-hidden rounded-lg border border-[#D8DCE3] bg-white text-left whitespace-normal shadow-xl sm:absolute sm:top-auto sm:right-0 sm:mt-1.5"
        >
          {/* Header */}
          <div className="flex items-center justify-between gap-2 border-b border-[#E8EBF0] bg-[#F9FAFB] px-3.5 py-2.5">
            <div className="flex items-center gap-2">
              <span className="text-[13px] font-bold text-[#111827]">Thông báo</span>
              {computedUnread > 0 && (
                <span className="tabular-nums rounded-full border border-[#FECDD3] bg-[#FFF1F2] px-2 py-0.5 text-[10.5px] font-semibold text-[#C8102E]">
                  {computedUnread} chưa đọc
                </span>
              )}
            </div>
            {computedUnread > 0 && (
              <button
                type="button"
                disabled={markingAll}
                onClick={handleMarkAllRead}
                className="inline-flex items-center gap-1 rounded border border-[#D8DCE3] bg-white px-2 py-1 text-[11px] font-medium text-[#374151] transition hover:bg-[#F3F4F6] disabled:opacity-50"
              >
                {markingAll ? (
                  <Loader2 className="h-3 w-3 animate-spin text-emerald-600" />
                ) : (
                  <CheckCheck className="h-3 w-3 text-emerald-600" />
                )}
                Đọc tất cả
              </button>
            )}
          </div>

          {/* Filter tabs */}
          <div className="flex items-center gap-1.5 border-b border-[#E8EBF0] px-3.5 py-1.5 text-[11px]">
            <button
              type="button"
              onClick={() => setFilter('ALL')}
              className={`tabular-nums rounded-full px-2.5 py-0.5 font-medium transition ${
                filter === 'ALL'
                  ? 'bg-[#C8102E] text-white'
                  : 'bg-[#F3F4F6] text-[#4B5563] hover:bg-[#E5E7EB]'
              }`}
            >
              Tất cả ({notifications.length})
            </button>
            <button
              type="button"
              onClick={() => setFilter('UNREAD')}
              className={`tabular-nums rounded-full px-2.5 py-0.5 font-medium transition ${
                filter === 'UNREAD'
                  ? 'bg-[#C8102E] text-white'
                  : 'bg-[#F3F4F6] text-[#4B5563] hover:bg-[#E5E7EB]'
              }`}
            >
              Chưa đọc ({computedUnread})
            </button>
          </div>

          {/* Body */}
          <div className="max-h-[360px] divide-y divide-[#E8EBF0] overflow-y-auto">
            {loading ? (
              <div className="flex items-center justify-center gap-2 py-10 text-xs text-[#6B7280]">
                <Loader2 className="h-4 w-4 animate-spin text-[#C8102E]" />
                Đang tải thông báo...
              </div>
            ) : error ? (
              <div className="m-3 flex items-start gap-2 rounded border border-rose-200 bg-[#FFF1F2] p-2.5 text-xs text-rose-900">
                <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-[#C8102E]" />
                <span>{error}</span>
              </div>
            ) : visibleItems.length === 0 ? (
              <div className="px-4 py-10 text-center text-xs text-[#6B7280]">
                {filter === 'UNREAD' ? 'Bạn đã đọc hết thông báo.' : 'Chưa có thông báo nào.'}
              </div>
            ) : (
              visibleItems.map((tb) => (
                <div
                  key={tb.id}
                  className={`flex items-start justify-between gap-2.5 px-3.5 py-2.5 text-xs transition ${
                    tb.daDoc ? 'bg-white hover:bg-[#F9FAFB]' : 'bg-[#FFF1F2]/45 hover:bg-[#FFF1F2]/70'
                  }`}
                >
                  <div className="min-w-0 flex-1 space-y-1">
                    <div className="flex flex-wrap items-center gap-1.5">
                      <span
                        className={`rounded-sm px-1.5 py-0.5 text-[10px] font-medium ${
                          NOTIFICATION_TYPE_STYLES[tb.loaiThongBao] ||
                          'border border-slate-200 bg-slate-50 text-slate-700'
                        }`}
                      >
                        {NOTIFICATION_TYPE_LABELS[tb.loaiThongBao] || tb.loaiThongBao}
                      </span>
                      {!tb.daDoc && (
                        <span
                          aria-label="Chưa đọc"
                          className="h-2 w-2 shrink-0 rounded-full bg-[#C8102E]"
                        />
                      )}
                    </div>
                    <div className="font-semibold leading-snug text-[#111827]">{tb.tieuDe}</div>
                    <p className="leading-relaxed text-[#4B5563]">{tb.noiDung}</p>
                    <div className="tabular-nums text-[10.5px] text-[#6B7280]">
                      {formatDateTimeVN(tb.thoiGianGui)} · {tb.tenNguoiGui || 'Hệ thống'}
                      {tb.maPhieu ? ` · ${tb.maPhieu}` : ''}
                    </div>
                  </div>
                  {!tb.daDoc && (
                    <button
                      type="button"
                      disabled={markingId === tb.id || markingAll}
                      onClick={() => handleMarkRead(tb.id)}
                      className="shrink-0 rounded border border-[#D8DCE3] bg-white px-2 py-1 text-[10.5px] font-medium text-[#374151] transition hover:border-[#FECDD3] hover:text-[#C8102E] disabled:opacity-50"
                    >
                      {markingId === tb.id ? '...' : 'Đã đọc'}
                    </button>
                  )}
                </div>
              ))
            )}
          </div>

          {/* Footer */}
          <div className="border-t border-[#E8EBF0] bg-[#F9FAFB] px-3.5 py-2 text-center">
            <Link
              to={isBorrower ? '/borrow/history' : '/staff/loans'}
              onClick={onClose}
              className="text-[11.5px] font-semibold text-[#C8102E] transition hover:underline"
            >
              {isBorrower ? 'Xem lịch sử phiếu mượn' : 'Mở Quản lý mượn, trả'}
            </Link>
          </div>
        </div>
      )}
    </div>
  );
}
