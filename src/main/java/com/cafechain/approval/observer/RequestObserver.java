package com.cafechain.approval.observer;

/** Observer pattern - Observer interface. Anything that wants to react to request changes implements this. */
@FunctionalInterface
public interface RequestObserver {
    void onEvent(RequestEvent event);
}
