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

  useFocusEffect(
    useCallback(() => {
      refresh();
      return undefined;
    }, [refresh]),
  );

  useEffect(() => {
    const subscription = AppState.addEventListener('change', (state) => {
      if (state === 'active') refresh();
    });
    return () => subscription.remove();
  }, [refresh]);

  return { status, refresh };
}
