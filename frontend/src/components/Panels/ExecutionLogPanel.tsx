import { useExecutionStore } from '../../stores/executionStore';
import './ExecutionLogPanel.css';

export function ExecutionLogPanel() {
  const { logs, status } = useExecutionStore();

  if (logs.length === 0 && !status) return null;

  return (
    <div className="execution-log">
      <div className="log-header">
        <span>执行日志</span>
        <span className={`log-status log-status-${status?.toLowerCase()}`}>{status}</span>
      </div>
      <div className="log-body">
        {logs.map((log, i) => (
          <div key={i} className={`log-entry log-${log.level.toLowerCase()}`}>
            <span className="log-time">{new Date(log.timestamp).toLocaleTimeString()}</span>
            <span className="log-node">[{log.nodeKey || '系统'}]</span>
            <span className="log-msg">{log.message}</span>
          </div>
        ))}
      </div>
    </div>
  );
}
