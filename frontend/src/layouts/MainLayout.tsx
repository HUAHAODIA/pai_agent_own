import { NodePalette } from '../components/Sidebar/NodePalette';
import { WorkflowCanvas } from '../components/Canvas/WorkflowCanvas';
import { NodeConfigPanel } from '../components/Panels/NodeConfigPanel';
import { WorkflowPanel } from '../components/Panels/WorkflowPanel';
import { ExecutionLogPanel } from '../components/Panels/ExecutionLogPanel';
import './MainLayout.css';

export function MainLayout() {
  return (
    <div className="main-layout">
      <WorkflowPanel />
      <div className="main-body">
        <NodePalette />
        <div className="main-canvas">
          <WorkflowCanvas />
          <ExecutionLogPanel />
        </div>
        <NodeConfigPanel />
      </div>
    </div>
  );
}
