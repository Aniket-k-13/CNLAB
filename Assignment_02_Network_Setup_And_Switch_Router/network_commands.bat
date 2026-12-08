@echo off
echo === ipconfig /all ===
ipconfig /all
echo === ping 127.0.0.1 ===
ping -n 4 127.0.0.1
echo === pathping 127.0.0.1 ===
pathping -n -h 2 -q 2 -p 50 127.0.0.1
echo === arp -a ===
arp -a
echo === netstat -ano ===
netstat -ano | more
echo === nbtstat -n ===
nbtstat -n
echo === nslookup dns.google ===
nslookup dns.google
echo === route print -4 ===
route print -4
echo === tracert -d -h 5 8.8.8.8 ===
tracert -d -h 5 -w 1000 8.8.8.8
