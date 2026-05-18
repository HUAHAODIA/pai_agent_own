import { ReactFlowProvider } from '@xyflow/react';
import { MainLayout } from './layouts/MainLayout';

function App() {
  return (
    <ReactFlowProvider>
      <MainLayout />
    </ReactFlowProvider>
  );
}

export default App;
