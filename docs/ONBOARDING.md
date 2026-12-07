# U07 interactive onboarding

Six real routes/targets: add alarm/time editor, smart wake toggle, challenge practice, new music playlist, widget section, theme selector. The nonmodal coach leaves actual controls usable; navigation is explicit and the user may collapse the panel, skip, go back or finish. The guide does not schedule an alarm, grant permissions, create a playlist or change a theme on its own. Actual user actions retain their normal effects. Route saveable state and music drafts are retained by the existing navigation architecture.

Fresh setup atomically records a pending first guide, consumed when completed or skipped. Existing installs with setup already complete see an optional What's new prompt, not forced onboarding. Release acknowledgement is monotonic by versionCode; replay is available in General settings. A process restart can resume saveable tour state or re-offer an unfinished first guide. Tutorial state is device-local and not imported from backup.

Acceptance: fresh install, upgrade with existing alarms, skip/relaunch, replay and finish, next/previous, navigate away/return, rotate, Persian RTL and English, compact screens and large font, music editor draft, launcher with/without pin support; check no unsolicited scheduling or permission prompt. Physical acceptance pending.
