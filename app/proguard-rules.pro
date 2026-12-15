# Glass Launcher – R8 rules.
# The media listener service is referenced from the manifest (kept automatically).
# StatusBarManager.expandNotificationsPanel is called through reflection on a
# framework class, so nothing in the app itself needs to be kept for it.
