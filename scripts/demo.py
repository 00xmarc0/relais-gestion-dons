"""Charge des données fictives dans une base métier vide, via la passerelle."""
import getpass
import json
import os
from datetime import date, timedelta
from urllib.request import Request, urlopen
from urllib.error import HTTPError

BASE = os.getenv("BASE_URL", "http://localhost:8080") + "/api/"
token = ""

def call(path, data=None):
    headers = {"Content-Type": "application/json", "Authorization": "Bearer " + token}
    body = json.dumps(data).encode() if data is not None else None
    request = Request(BASE + path, body, headers)
    try:
        with urlopen(request, timeout=20) as response:
            return json.load(response)
    except HTTPError as error:
        raise SystemExit(f"{path}: {error.code} {error.read().decode()}") from error

if __name__ == "__main__":
    token = call("auth/login", {"email": os.getenv("ADMIN_EMAIL", "admin@association.test"),
                 "password": os.getenv("ADMIN_PASSWORD") or getpass.getpass("Mot de passe administrateur : ")})["token"]
    if any(call(path) for path in ["associations", "donateurs", "campagnes", "dons"]):
        raise SystemExit("Le chargement de démonstration nécessite un répertoire vide.")
    associations = [call("associations", dict(nom=n, ville=v, objet=o))["id"] for n,v,o in [
        ("Atlas Solidaire","Agadir","Accès aux fournitures scolaires"),("Source du Souss","Taroudant","Accès à l’eau potable"),
        ("Main Tendue","Tiznit","Soutien alimentaire de proximité")]]
    donors = [call("donateurs",dict(nom=n,email=f"contact{i}@exemple.test"))["id"] for i,n in enumerate(
        ["Donateur Atlas","Collectif Al Amal","Coopérative Tifaout","Cercle Anar"])]
    today = date.today()
    campaigns = [call("campagnes",dict(nom=n,associationId=a,objectif=g,debut=str(today-timedelta(days=45)),fin=str(today+timedelta(days=60))))["id"]
        for a,n,g in zip(associations, ["Cartables pour tous","Eau pour les villages","Paniers solidaires"], [15000,40000,10000])]
    for i,(person,campaign,amount) in enumerate([(0,0,3500),(1,1,8000),(2,2,2650),(3,0,4200),(1,2,1250),(0,1,7000)]):
        call("dons",dict(donateurId=donors[person],campagneId=campaigns[campaign],montant=amount,dateDon=str(today-timedelta(days=5-i))))
    print("3 associations, 4 donateurs, 3 campagnes et 6 dons créés. Total : 26 600 MAD.")
