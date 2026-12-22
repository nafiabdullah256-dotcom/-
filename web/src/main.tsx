import { StrictMode, useEffect, useState } from 'react';
import { createRoot } from 'react-dom/client';
import { registerSW } from 'virtual:pwa-register';
import { App } from './App';
import './index.css';

function Root() {
  const [swReady, setSwReady] = useState(false);

  useEffect(() => {
    if (!('serviceWorker' in navigator)) return;

    const updateSW = registerSW({
      immediate: true,
      onRegisteredSW() {
        setSwReady(true);
      },
      onOfflineReady() {
        setSwReady(true);
      },
      onNeedRefresh() {
        void updateSW(true);
      },
    });
  }, []);

  return <App swReady={swReady} />;
}

const rootElement = document.getElementById('root');
if (rootElement) {
  createRoot(rootElement).render(
    <StrictMode>
      <Root />
    </StrictMode>
  );
}
