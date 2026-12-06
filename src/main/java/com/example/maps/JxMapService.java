package com.example.maps;

import org.jxmapviewer.JXMapViewer;

/** Map operations and widget access needed by the JXMapViewer gameplay adapter. */
public interface JxMapService extends MapService {
  /** Returns the initialized widget used to inspect visible tiles and frame the reveal. */
  JXMapViewer getViewer();

  /** Registers the callback for player marker changes on the Swing event thread. */
  void onSelectionChanged(Runnable listener);
}
