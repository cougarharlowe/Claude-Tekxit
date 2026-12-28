#!/bin/bash
cd /home/user/oreline/v3
{ cat head.html body.html; sed '/^if(typeof module/d' model.js; cat text.js page.js parts.js; printf '}\n</script>\n'; cat hot.html; printf '</body>\n</html>\n'; } > index.html
wc -c index.html
