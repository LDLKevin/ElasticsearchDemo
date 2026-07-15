
@echo off
echo Attempting to stop Elasticsearch (by window title)...
taskkill /FI "WINDOWTITLE eq elasticsearch-9.1.2*" /F
echo Done (if a window was found). You can also close the ES console window manually.
pause
