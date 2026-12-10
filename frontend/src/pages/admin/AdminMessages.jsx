import { useState } from 'react';
import Pagination from '../../components/Pagination';
import { EmptyState, ErrorState, Loader } from '../../components/States';
import useFetch from '../../hooks/useFetch';
import { adminService } from '../../services';
import { formatDateTime } from '../../utils/format';

export default function AdminMessages() {
  const [page, setPage] = useState(0);
  const { data, loading, error, reload } = useFetch(() => adminService.messages({ page, size: 10 }), [page]);
  return (
    <>
      <h1 className="dash-title">Contact messages</h1>
      {loading && !data ? <Loader /> : error ? <ErrorState message={error} onRetry={reload} /> : data.content.length === 0 ? (
        <div className="panel panel-body"><EmptyState title="No messages yet">Messages sent from the Contact page appear here.</EmptyState></div>
      ) : (
        <>
          <ul className="message-list">
            {data.content.map((m) => (
              <li key={m.id} className="panel panel-body">
                <div className="row-between"><strong>{m.name}</strong><span className="muted small">{formatDateTime(m.createdAt)}</span></div>
                <a href={`mailto:${m.email}`} className="small">{m.email}</a>
                <p style={{ margin: '.6rem 0 0', whiteSpace: 'pre-wrap' }}>{m.message}</p>
              </li>
            ))}
          </ul>
          <Pagination page={data.page} totalPages={data.totalPages} onChange={setPage} />
        </>
      )}
    </>
  );
}
