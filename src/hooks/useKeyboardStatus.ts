import { useCallback, useEffect, useState } from 'react';
import { AppState } from 'react-native';
import { useFocusEffect } from 'expo-router';
import { CoreEngine, type KeyboardStatus } from '@/lib/core';

const initial: KeyboardStatus = {
  enabled: false,
  selected: false,
  enabledIds: '',
  selectedId: '',
};

export function useKeyboardStatus() {
  const [status, setStatus] = useState<KeyboardStatus>(initial);

  const refresh = useCallback(() => {
    try {
      setStatus(CoreEngine.keyboardStatus());
    } catch (error) {
      console.warn('Could not read keyboard status', error);
    }
  }, []);

  // Android's keyboard picker opens over the app without changing AppState,
  // so until Fidel is both on and chosen, check again every second.
  const done = status.enabled && status.selected;
  useFocusEffect(
    useCallback(() => {
      refresh();
      if (done) return undefined;
      const id = setInterval(refresh, 1000);
      return () => clearInterval(id);
    }, [refresh, done]),
  );

  useEffect(() => {
    const subscription = AppState.addEventListener('change', (state) => {
      if (state === 'active') refresh();
    });
    return () => subscription.remove();
  }, [refresh]);

  return { status, refresh };
}
