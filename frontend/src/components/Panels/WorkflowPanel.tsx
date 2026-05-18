import { useWorkflowStore } from '../../stores/workflowStore';
import { useExecutionStore } from '../../stores/executionStore';
import { executionApi } from '../../services/executionApi';
import './WorkflowPanel.css';

export function WorkflowPanel() {
  const { workflowName, workflowId, saveWorkflow, setName } = useWorkflowStore();
  const { isRunning, executionId, startExecution, setStatus, reset } = useExecutionStore();

  const handleSave = () => saveWorkflow();

  const handleRun = async () => {
    if (!workflowId) {
      alert('请先保存工作流');
      return;
    }
    try {
      const resp = await executionApi.start(workflowId, { input: '开始执行' });
      startExecution(resp.executionId);

      // Connect to SSE
      const eventSource = new EventSource(`http://localhost:8080/api/executions/${resp.executionId}/events`);

      eventSource.addEventListener('node_completed', (e) => {
        const data = JSON.parse(e.data);
        useExecutionStore.getState().addLog({
          id: Date.now(),
          nodeKey: data.nodeKey,
          level: 'INFO',
          message: `节点 ${data.nodeKey} 执行完成`,
          timestamp: data.timestamp,
        });
      });

      eventSource.addEventListener('execution_completed', () => {
        setStatus('COMPLETED');
        eventSource.close();
      });

      eventSource.addEventListener('execution_failed', () => {
        setStatus('FAILED');
        eventSource.close();
      });

      eventSource.addEventListener('node_waiting', (evt) => {
        setStatus('PAUSED');
        useExecutionStore.getState().addLog({
          id: Date.now(),
          nodeKey: JSON.parse(evt.data).nodeKey,
          level: 'INFO',
          message: `等待人工输入...`,
          timestamp: new Date().toISOString(),
        });
      });

      eventSource.onerror = () => {
        eventSource.close();
      };
    } catch (err) {
      alert('执行失败: ' + err);
    }
  };

  const handleStop = async () => {
    if (executionId) {
      await executionApi.stop(executionId);
    }
    reset();
  };

  return (
    <div className="workflow-panel">
      <input
        className="workflow-name"
        value={workflowName}
        onChange={e => setName(e.target.value)}
        placeholder="工作流名称"
      />
      <div className="workflow-actions">
        <button className="btn btn-save" onClick={handleSave} disabled={isRunning}>
          保存
        </button>
        {!isRunning ? (
          <button className="btn btn-run" onClick={handleRun} disabled={!workflowId}>
            运行
          </button>
        ) : (
          <button className="btn btn-stop" onClick={handleStop}>
            停止
          </button>
        )}
      </div>
    </div>
  );
}
