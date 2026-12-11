# Online cover lookup (personal testing only)

On the visualizer test branch, turn on **Player → Settings → Look up missing covers (test)**.
An embedded cover takes priority. A missing cover can be filled only by an exact normalized
artist and album title, or by an exact artist and single title if the album tag is absent.
Ambiguous matches, unavailable art, and catalog failures leave the existing placeholder.
Player settings show whether the file lacks tags, the release is unmatched, the archive has
no cover, or a service error occurred. The last case can be retried without changing tracks.
The owner's private test APK defaults to on for fresh installs and preserves saved settings.
Source builds default to off. Neither playback nor the local music file is modified.

[MusicBrainz API terms](https://musicbrainz.org/doc/MusicBrainz_API/FAQ) distinguish noncommercial
use from commercial access. The [Cover Art Archive API](https://musicbrainz.org/doc/Cover_Art_Archive/API)
serves artwork linked to releases; availability is not a blanket license from the copyright owner.
Do not ship this provider in a commercial distribution without resolving both catalog access and
artwork-use rights. No search results or artwork are bundled.
