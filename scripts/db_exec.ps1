# db_exec.ps1 <sql-file> <dbname> <user> <password>
param([string]$File, [string]$Db = "campusmind", [string]$User = "omm", [string]$Pass = "OpenGauss@123")
docker cp $File campusmind-db:/tmp/dbexec.sql | Out-Null
docker exec campusmind-db sh -c "export LD_LIBRARY_PATH=/usr/local/opengauss/lib; /usr/local/opengauss/bin/gsql -d $Db -U $User -W $Pass -f /tmp/dbexec.sql"
exit $LASTEXITCODE
