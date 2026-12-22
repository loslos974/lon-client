package com.example.examplemod.client.render;

import java.util.HashSet;
import java.util.List;

public final class HeldModelsCheck {
    private HeldModelsCheck() {}

    public static void verify() {
        for (int finish=0;finish<5;finish++) {
            var bodies=new HashSet<Integer>();
            for (int id=0;id<=KnifeModels.HOOK;id++) {
                var model=KnifeModels.model(id,finish);
                if (model!=KnifeModels.model(id,finish) || model.body().faces.isEmpty()
                    || !bodies.add(model.body().faces.hashCode())) throw new AssertionError("Invalid model "+id);
                if ((id==KnifeModels.SCANNER || id==KnifeModels.STAFF) && model.moving().faces.isEmpty())
                    throw new AssertionError("Missing animated part "+id);
                for (var mesh:List.of(model.body(),model.moving(),model.second())) {
                    for (var face:mesh.faces) {
                        if (!face.a().isFinite() || !face.b().isFinite() || !face.c().isFinite()
                            || !face.d().isFinite() || !face.normal().isFinite()
                            || Math.abs(face.normal().length()-1)>.001f) throw new AssertionError("Bad face "+id);
                    }
                }
            }
        }
        System.out.println("Checked 9 held models across 5 finishes.");
    }
}
