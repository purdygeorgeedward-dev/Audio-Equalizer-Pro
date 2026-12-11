# Full-screen Butterchurn prototype

This branch adds **Player → Now playing view → Full-screen Visualizer** for local tracks.
Allow the app's existing audio capture permission if prompted; start a local file and tap again.
The test build is separate from the regular app and does not need browser notification access.

Three original looks: Aurora Tunnel, Ember Current, and Indigo Orbit. Prev and Next change the look.
Close or Android Back closes the display without telling the player to pause or seek.
The renderer is a network-blocked local WebView and consumes the existing visualizer's unsigned,
mono waveform; no audio is replayed or sent to a server. Rendering is capped near 30 fps at
no more than 640 pixels on the longest edge. The built-in spectrum is unchanged.

Butterchurn 2.6.7 is bundled from the npm registry's pinned distribution with its MIT license
in `assets/butterchurn/LICENSE.txt`. The checked-in minified file SHA-256 is
`4e67421bc18d48fac4a6ff4e69e2778f770737fbdd4e323438da154085b4818d`.
No community preset pack or extra image bundle is included.

A26 acceptance: play an MP3, open the visualizer, switch through all three looks, rotate,
close, and confirm the track played continuously. Reopen after switching tracks and verify
that the frames react to the new material. Check readability and sustained performance with
the display on. This is a prototype, not a rollout request.
