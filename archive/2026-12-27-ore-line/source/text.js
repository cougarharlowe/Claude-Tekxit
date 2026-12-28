const TODO=[
['Get sand moving',`<p>Every ore takes 3 sand. You have 11,703, enough for 3,901 of your 156,506 ores. Nothing refills the Black Hole Unit on the sand ring, and both Rotary Macerators, at 245, 64, 339 and 340, are stopped: 64 sand fills each output and nothing takes it out.</p><ul><li>Put an ME Import Bus on each macerator and keep both fed with cobble. Together they make about 11,000 sand an hour, enough for 4 columns.</li><li>All 16 columns need 9 macerators, and with the spare stations 10. Or try one Material StoneWork Factory: it makes sand from water and lava, by my estimate 7,000 or more an hour, with no cobble to carry.</li><li>To refill the ring from the ME, put an ME Interface that keeps sand at 219, 64, 309 and a servo on the duct at 218, 64, 309, on the side facing it. Seven cables reach your dust interface: 220, 64 from z309 to 313, then 220, 65, 313 and 220, 66, 313.</li></ul>`],
['Give the five z298 sieves a way out',`<p>Their dust ducts stop at y61. Place 17 opaque itemducts at y60: x206 to 218 along z298, then x206 and x218 at z299 and z300. They meet your dust line at z301. You have 1,834.</p>`],
['Switch washer 208, 71, 304 on',`<p>The item conduit face above it is set to Disabled. Set it to Insert.</p>`],
['Open the filters',`<p>Take the ore filter out of the conduit face above every washer and give all of them the same priority. Turn on Round Robin on the four faces that pull from the ore chest.</p><ul><li>Make one pattern per ore: 1 ore in, 3 dust out. About 56,000 of your Thermal copper, tin, aluminum and lead ores have no pattern today.</li><li>To wash ore without ordering dust each time, put a cable at 215, 75, 304 with an Export Bus facing the ore chest, and give it the ores you want washed.</li><li>Keep zinc ore out. I found no zinc dust in your pack, so one zinc ore blocks a washer until you take it out by hand.</li></ul>`],
['Build the ring, then add the spare stations',`<p>Both are drawn below. The ring alone already helps mixed orders, because no station waits for its own washer any more. Do it once sand keeps up.</p>`],
];
const RINGDO=[
`<p>Let the line run empty, so no station or sieve holds ore meat. In your save from 12:47 AM they were all empty. If a sieve keeps less than 100 mB, break it and place it again.</p>`,
`<p>Take out the old pressurized conduits with your wrench (sneak and right-click). An Ender conduit won't go into a spot that still has an old one. The 32 at y70 along z299, z300, z308 and z309 aren't needed any more.</p>`,
`<p>Place the 82 Ender conduits from the table. They join up by themselves, and all of these spots are free or hold an old conduit.</p>`,
`<p>Set the faces while the line is still empty, and leave the channels on green and Self Feed off.</p><ul><li>Under all 16 washers: Extract, Always active, Round Robin on. A washer face left on In/Out lets other washers' ore meat run into its meat tank.</li><li>On top of all 16 stations: Insert.</li></ul>`,
`<p>Send 32 iron and 32 copper through and watch the sieves run empty. Then write to me here, and I'll check in the server log that the patch is working on your ring.</p>`,
];
const RINGAT=[
['y70, under the washers','z301 and z307, x207 to 217',22],
['y70, the two z304 washers','x207, 208, 216 and 217, z304',4],
['y69, long sides','z299 and z309, x207 to 217',22],
['y69, short sides','x207 and x217, z300 to 308',18],
['y68, on top of each station','the 16 spots that have a conduit now',16],
];
const KH=['Part','A','B','C','D'];
const KIT=[
['Station, y67','205, 300','219, 300','205, 308','219, 308'],
['Magma, y66','205, 300','219, 300','205, 308','219, 308'],
['Packed ice, y67','205, 299','219, 299','205, 309','219, 309'],
['Link to the ring, y69','205 and 206, 300','218 and 219, 300','205 and 206, 308','218 and 219, 308'],
['Link to the ring, y68','205, 300','219, 300','205, 308','219, 308'],
['Pipe to the sieve, y67 to 64','204, 300','220, 300','204, 308','220, 308'],
['Pipe to the sieve, y64','205, 300','219, 300','205, 308','219, 308'],
['Sieve, y64','206, 300','218, 300','206, 308','218, 308'],
['Dust duct, y63','206, 300','218, 300','206, 308','218, 308'],
['Power duct, y67','206, 300 to 302','218, 300','206, 306 to 308','218, 308'],
];
