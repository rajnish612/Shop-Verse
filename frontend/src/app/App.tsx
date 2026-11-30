import { BrowserRouter } from "react-router";

import { AuthProvider } from "./providers/AuthContext";

import { Toaster } from "sonner";

import { MotionConfig } from "motion/react";
import AppRouter from "./AppRouter";
function App() {
  return (
    <>
      <Toaster position="top-right" richColors closeButton />
      <MotionConfig reducedMotion="user">
        <BrowserRouter>
          <AuthProvider>
            <AppRouter />
          </AuthProvider>
        </BrowserRouter>
      </MotionConfig>
    </>
  );
}

export default App;
